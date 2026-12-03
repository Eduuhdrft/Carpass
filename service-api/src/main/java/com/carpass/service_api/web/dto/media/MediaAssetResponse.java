package com.carpass.service_api.web.dto.media;

import java.time.LocalDateTime;
import java.util.UUID;

import com.carpass.service_api.domain.enums.MediaEntityType;
import com.carpass.service_api.domain.model.MediaAsset;

public record MediaAssetResponse(
		UUID id,
		MediaEntityType entityType,
		UUID entityId,
		String objectKey,
		String url,
		String contentType,
		int sizeBytes,
		LocalDateTime createdAt) {

	public static MediaAssetResponse from(MediaAsset asset, String publicUrl) {
		return new MediaAssetResponse(asset.getId(), asset.getEntityType(), asset.getEntityId(),
				asset.getObjectKey(), publicUrl, asset.getContentType(), asset.getSizeBytes(), asset.getCreatedAt());
	}
}
