package com.carpass.service_api.service.impl;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.carpass.service_api.domain.enums.MediaEntityType;
import com.carpass.service_api.domain.enums.Role;
import com.carpass.service_api.domain.model.MediaAsset;
import com.carpass.service_api.domain.model.User;
import com.carpass.service_api.domain.model.Workshop;
import com.carpass.service_api.exception.BusinessException;
import com.carpass.service_api.exception.ConflictException;
import com.carpass.service_api.exception.ForbiddenOperationException;
import com.carpass.service_api.exception.ResourceNotFoundException;
import com.carpass.service_api.repository.MediaAssetRepository;
import com.carpass.service_api.repository.PartRepository;
import com.carpass.service_api.repository.WorkOrderRepository;
import com.carpass.service_api.repository.WorkshopRepository;
import com.carpass.service_api.security.CurrentUser;
import com.carpass.service_api.service.MediaService;
import com.carpass.service_api.service.R2StorageService;
import com.carpass.service_api.web.dto.media.ConfirmMediaRequest;
import com.carpass.service_api.web.dto.media.MediaAssetResponse;
import com.carpass.service_api.web.dto.media.PresignUploadRequest;
import com.carpass.service_api.web.dto.media.PresignUploadResponse;

@Service
public class MediaServiceImpl implements MediaService {

	private static final int MAX_FILE_BYTES = 2_097_152;
	private static final Pattern UUID_FILENAME_SUFFIX = Pattern
			.compile("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$");

	private static final Map<String, String> ALLOWED_MIME_TYPES = Map.of(
			"image/webp", "webp",
			"image/jpeg", "jpg",
			"image/png", "png");

	private final MediaAssetRepository mediaAssetRepository;
	private final WorkshopRepository workshopRepository;
	private final WorkOrderRepository workOrderRepository;
	private final PartRepository partRepository;
	private final R2StorageService r2StorageService;
	private final CurrentUser currentUser;

	public MediaServiceImpl(MediaAssetRepository mediaAssetRepository, WorkshopRepository workshopRepository,
			WorkOrderRepository workOrderRepository, PartRepository partRepository,
			R2StorageService r2StorageService, CurrentUser currentUser) {
		this.mediaAssetRepository = mediaAssetRepository;
		this.workshopRepository = workshopRepository;
		this.workOrderRepository = workOrderRepository;
		this.partRepository = partRepository;
		this.r2StorageService = r2StorageService;
		this.currentUser = currentUser;
	}

	@Override
	@Transactional(readOnly = true)
	public PresignUploadResponse presign(PresignUploadRequest request) {
		UUID workshopId = currentUser.requireWorkshopId();
		enforceMutationRole(request.entityType());
		String ext = validateContentType(request.contentType());
		validateEntityOwnership(workshopId, request.entityType(), request.entityId());

		String objectKey = buildObjectKey(workshopId, request.entityType(), request.entityId(), ext);
		String uploadUrl = r2StorageService.createPresignedPutUrl(
				objectKey, normalizeMime(request.contentType()), request.sizeBytes());
		String publicUrl = r2StorageService.buildPublicUrl(objectKey);

		return new PresignUploadResponse(uploadUrl, objectKey, publicUrl,
				r2StorageService.getPresignExpirationSeconds());
	}

	@Override
	@Transactional
	public MediaAssetResponse confirm(ConfirmMediaRequest request) {
		UUID workshopId = currentUser.requireWorkshopId();
		enforceMutationRole(request.entityType());
		String ext = validateContentType(request.contentType());
		validateEntityOwnership(workshopId, request.entityType(), request.entityId());

		String expectedPrefix = "workshops/" + workshopId + "/" + request.entityType().name().toLowerCase() + "/"
				+ request.entityId() + "/";
		validateObjectKey(request.objectKey(), expectedPrefix, ext);

		if (mediaAssetRepository.existsByObjectKey(request.objectKey())) {
			throw new ConflictException("Este arquivo ja foi registrado.");
		}

		int verifiedSize = r2StorageService.verifyObjectAndGetSize(request.objectKey(), MAX_FILE_BYTES);
		int finalSize = verifiedSize > 0 ? verifiedSize : request.sizeBytes();

		Workshop workshop = workshopRepository.findById(workshopId)
				.orElseThrow(() -> ResourceNotFoundException.of("Oficina"));
		User user = currentUser.requireUser();

		MediaAsset asset = new MediaAsset();
		asset.setWorkshop(workshop);
		asset.setEntityType(request.entityType());
		asset.setEntityId(request.entityId());
		asset.setObjectKey(request.objectKey());
		asset.setContentType(normalizeMime(request.contentType()));
		asset.setSizeBytes(finalSize);
		asset.setCreatedBy(user);
		mediaAssetRepository.save(asset);

		String publicUrl = r2StorageService.buildPublicUrl(asset.getObjectKey());
		if (request.entityType() == MediaEntityType.WORKSHOP_LOGO) {
			workshop.setLogoUrl(publicUrl);
			workshopRepository.save(workshop);
		}

		return MediaAssetResponse.from(asset, publicUrl);
	}

	@Override
	@Transactional(readOnly = true)
	public List<MediaAssetResponse> list(MediaEntityType entityType, UUID entityId) {
		UUID workshopId = currentUser.requireWorkshopId();
		validateEntityOwnership(workshopId, entityType, entityId);
		return mediaAssetRepository
				.findByWorkshopIdAndEntityTypeAndEntityIdOrderByCreatedAtDesc(workshopId, entityType, entityId)
				.stream()
				.map(asset -> MediaAssetResponse.from(asset, r2StorageService.buildPublicUrl(asset.getObjectKey())))
				.toList();
	}

	@Override
	@Transactional
	public void delete(UUID mediaId) {
		UUID workshopId = currentUser.requireWorkshopId();
		MediaAsset asset = mediaAssetRepository.findByIdAndWorkshopId(mediaId, workshopId)
				.orElseThrow(() -> ResourceNotFoundException.of("Arquivo"));
		enforceMutationRole(asset.getEntityType());

		if (asset.getEntityType() == MediaEntityType.WORKSHOP_LOGO) {
			Workshop workshop = asset.getWorkshop();
			String publicUrl = r2StorageService.buildPublicUrl(asset.getObjectKey());
			if (publicUrl.equals(workshop.getLogoUrl())) {
				workshop.setLogoUrl(null);
				workshopRepository.save(workshop);
			}
		}

		String objectKey = asset.getObjectKey();
		mediaAssetRepository.delete(asset);

		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override
				public void afterCommit() {
					r2StorageService.deleteObjectQuietly(objectKey);
				}
			});
		} else {
			r2StorageService.deleteObjectQuietly(objectKey);
		}
	}

	private void enforceMutationRole(MediaEntityType type) {
		if ((type == MediaEntityType.WORKSHOP_LOGO || type == MediaEntityType.PART)
				&& !currentUser.hasAnyRole(Role.OWNER, Role.MANAGER)) {
			throw new ForbiddenOperationException("Apenas proprietario ou gerente pode alterar esta midia.");
		}
	}

	private void validateObjectKey(String objectKey, String expectedPrefix, String expectedExt) {
		if (objectKey == null || !objectKey.startsWith(expectedPrefix) || objectKey.contains("..")) {
			throw new BusinessException("Chave de objeto invalida para esta oficina ou entidade.");
		}
		String fileName = objectKey.substring(expectedPrefix.length());
		String suffix = "." + expectedExt;
		if (!fileName.endsWith(suffix)) {
			throw new BusinessException("Extensao do arquivo nao corresponde ao Content-Type.");
		}
		String uuidPart = fileName.substring(0, fileName.length() - suffix.length());
		if (!UUID_FILENAME_SUFFIX.matcher(uuidPart).matches()) {
			throw new BusinessException("Formato de chave de objeto invalido.");
		}
	}

	private void validateEntityOwnership(UUID workshopId, MediaEntityType type, UUID entityId) {
		switch (type) {
			case WORK_ORDER -> workOrderRepository.findByIdAndWorkshopId(entityId, workshopId)
					.orElseThrow(() -> ResourceNotFoundException.of("Ordem de servico"));
			case PART -> partRepository.findByIdAndWorkshopId(entityId, workshopId)
					.orElseThrow(() -> ResourceNotFoundException.of("Peca"));
			case WORKSHOP_LOGO -> {
				if (!workshopId.equals(entityId)) {
					throw ResourceNotFoundException.of("Oficina");
				}
			}
		}
	}

	private String validateContentType(String contentType) {
		String normalized = normalizeMime(contentType);
		String ext = ALLOWED_MIME_TYPES.get(normalized);
		if (ext == null) {
			throw new BusinessException("Tipo de imagem nao suportado. Use WEBP, JPEG ou PNG.");
		}
		return ext;
	}

	private String normalizeMime(String contentType) {
		return contentType == null ? "" : contentType.trim().toLowerCase();
	}

	private String buildObjectKey(UUID workshopId, MediaEntityType type, UUID entityId, String ext) {
		return "workshops/" + workshopId + "/" + type.name().toLowerCase() + "/" + entityId + "/"
				+ UUID.randomUUID() + "." + ext;
	}
}
