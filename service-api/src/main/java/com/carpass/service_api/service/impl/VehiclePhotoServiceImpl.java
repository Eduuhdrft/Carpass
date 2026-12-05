package com.carpass.service_api.service.impl;

import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.carpass.service_api.domain.model.Vehicle;
import com.carpass.service_api.domain.model.VehiclePhoto;
import com.carpass.service_api.exception.BusinessException;
import com.carpass.service_api.exception.ResourceNotFoundException;
import com.carpass.service_api.repository.VehiclePhotoRepository;
import com.carpass.service_api.repository.VehicleRepository;
import com.carpass.service_api.security.CurrentUser;
import com.carpass.service_api.service.VehiclePhotoService;
import com.carpass.service_api.web.dto.vehicle.VehiclePhotoRequest;
import com.carpass.service_api.web.dto.vehicle.VehiclePhotoResponse;

@Service
public class VehiclePhotoServiceImpl implements VehiclePhotoService {

	private static final int MAX_PHOTOS_PER_VEHICLE = 8;
	private static final int MAX_PHOTO_BYTES = 450 * 1024;
	private static final Pattern PHOTO_DATA_URI = Pattern
			.compile("^data:image/(png|jpeg|jpg|webp);base64,([A-Za-z0-9+/]+=*)$");

	private final VehiclePhotoRepository photoRepository;
	private final VehicleRepository vehicleRepository;
	private final CurrentUser currentUser;

	public VehiclePhotoServiceImpl(VehiclePhotoRepository photoRepository, VehicleRepository vehicleRepository,
			CurrentUser currentUser) {
		this.photoRepository = photoRepository;
		this.vehicleRepository = vehicleRepository;
		this.currentUser = currentUser;
	}

	@Override
	@Transactional(readOnly = true)
	public List<VehiclePhotoResponse> list(UUID vehicleId) {
		UUID workshopId = currentUser.requireWorkshopId();
		loadVehicle(vehicleId, workshopId);
		return photoRepository
				.findByWorkshopIdAndVehicleIdOrderByCoverDescSortOrderAscCreatedAtAsc(workshopId, vehicleId)
				.stream()
				.map(VehiclePhotoResponse::from)
				.toList();
	}

	@Override
	@Transactional
	public VehiclePhotoResponse add(UUID vehicleId, VehiclePhotoRequest request) {
		UUID workshopId = currentUser.requireWorkshopId();
		Vehicle vehicle = loadVehicle(vehicleId, workshopId);

		long count = photoRepository.countByWorkshopIdAndVehicleId(workshopId, vehicleId);
		if (count >= MAX_PHOTOS_PER_VEHICLE) {
			throw new BusinessException("Limite maximo de 8 fotos por veiculo.");
		}

		String validatedUri = validateImageDataUri(request.imageDataUri());
		boolean shouldBeCover = count == 0 || Boolean.TRUE.equals(request.cover());

		if (shouldBeCover && count > 0) {
			clearCover(workshopId, vehicleId);
		}

		VehiclePhoto photo = new VehiclePhoto();
		photo.setWorkshop(vehicle.getWorkshop());
		photo.setVehicle(vehicle);
		photo.setImageUrl(validatedUri);
		photo.setCover(shouldBeCover);
		photo.setSortOrder((int) count);
		photoRepository.save(photo);

		return VehiclePhotoResponse.from(photo);
	}

	@Override
	@Transactional
	public VehiclePhotoResponse setCover(UUID vehicleId, UUID photoId) {
		UUID workshopId = currentUser.requireWorkshopId();
		loadVehicle(vehicleId, workshopId);

		VehiclePhoto target = photoRepository.findByIdAndWorkshopIdAndVehicleId(photoId, workshopId, vehicleId)
				.orElseThrow(() -> ResourceNotFoundException.of("Foto"));

		clearCover(workshopId, vehicleId);
		target.setCover(true);
		photoRepository.save(target);

		return VehiclePhotoResponse.from(target);
	}

	@Override
	@Transactional
	public void delete(UUID vehicleId, UUID photoId) {
		UUID workshopId = currentUser.requireWorkshopId();
		loadVehicle(vehicleId, workshopId);

		VehiclePhoto target = photoRepository.findByIdAndWorkshopIdAndVehicleId(photoId, workshopId, vehicleId)
				.orElseThrow(() -> ResourceNotFoundException.of("Foto"));

		boolean wasCover = target.isCover();
		photoRepository.delete(target);

		if (wasCover) {
			List<VehiclePhoto> remaining = photoRepository
					.findByWorkshopIdAndVehicleIdOrderByCoverDescSortOrderAscCreatedAtAsc(workshopId, vehicleId);
			if (!remaining.isEmpty()) {
				VehiclePhoto next = remaining.get(0);
				next.setCover(true);
				photoRepository.save(next);
			}
		}
	}

	private void clearCover(UUID workshopId, UUID vehicleId) {
		List<VehiclePhoto> all = photoRepository
				.findByWorkshopIdAndVehicleIdOrderByCoverDescSortOrderAscCreatedAtAsc(workshopId, vehicleId);
		for (VehiclePhoto p : all) {
			if (p.isCover()) {
				p.setCover(false);
				photoRepository.save(p);
			}
		}
	}

	private Vehicle loadVehicle(UUID vehicleId, UUID workshopId) {
		return vehicleRepository.findByIdAndWorkshopId(vehicleId, workshopId)
				.orElseThrow(() -> ResourceNotFoundException.of("Veiculo"));
	}

	private String validateImageDataUri(String raw) {
		if (raw == null || raw.isBlank()) {
			throw new BusinessException("Envie uma imagem PNG, JPG ou WEBP.");
		}
		Matcher matcher = PHOTO_DATA_URI.matcher(raw.trim());
		if (!matcher.matches()) {
			throw new BusinessException("Formato de imagem invalido. Use PNG, JPG ou WEBP.");
		}
		byte[] decoded;
		try {
			decoded = Base64.getDecoder().decode(matcher.group(2));
		} catch (IllegalArgumentException ex) {
			throw new BusinessException("Imagem em base64 invalida.");
		}
		if (decoded.length > MAX_PHOTO_BYTES) {
			throw new BusinessException("Cada foto deve ter no maximo 450 KB.");
		}
		return matcher.group();
	}
}
