package com.carpass.service_api.web.dto.media;

public record PresignUploadResponse(
		String uploadUrl,
		String objectKey,
		String publicUrl,
		long expiresInSeconds) {
}
