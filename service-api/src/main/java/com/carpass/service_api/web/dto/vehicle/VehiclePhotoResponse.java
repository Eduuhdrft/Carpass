package com.carpass.service_api.web.dto.vehicle;

import java.time.LocalDateTime;
import java.util.UUID;

import com.carpass.service_api.domain.model.VehiclePhoto;

public record VehiclePhotoResponse(
		UUID id,
		String imageUrl,
		boolean cover,
		int sortOrder,
		LocalDateTime createdAt) {

	public static VehiclePhotoResponse from(VehiclePhoto photo) {
		return new VehiclePhotoResponse(photo.getId(), photo.getImageUrl(), photo.isCover(),
				photo.getSortOrder(), photo.getCreatedAt());
	}
}
