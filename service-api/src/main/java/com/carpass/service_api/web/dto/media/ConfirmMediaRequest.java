package com.carpass.service_api.web.dto.media;

import java.util.UUID;

import com.carpass.service_api.domain.enums.MediaEntityType;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ConfirmMediaRequest(
		@NotNull
		MediaEntityType entityType,

		@NotNull
		UUID entityId,

		@NotBlank
		@Size(max = 300)
		String objectKey,

		@NotBlank
		@Size(max = 60)
		String contentType,

		@Min(1)
		@Max(2097152)
		int sizeBytes) {
}
