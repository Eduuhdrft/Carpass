package com.carpass.service_api.service;

import java.util.List;
import java.util.UUID;

import com.carpass.service_api.domain.enums.MediaEntityType;
import com.carpass.service_api.web.dto.media.ConfirmMediaRequest;
import com.carpass.service_api.web.dto.media.MediaAssetResponse;
import com.carpass.service_api.web.dto.media.PresignUploadRequest;
import com.carpass.service_api.web.dto.media.PresignUploadResponse;

public interface MediaService {

	PresignUploadResponse presign(PresignUploadRequest request);

	MediaAssetResponse confirm(ConfirmMediaRequest request);

	List<MediaAssetResponse> list(MediaEntityType entityType, UUID entityId);

	void delete(UUID mediaId);
}
