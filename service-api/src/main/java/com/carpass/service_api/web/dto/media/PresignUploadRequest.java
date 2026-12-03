package com.carpass.service_api.web.dto.media;

import java.util.UUID;

import com.carpass.service_api.domain.enums.MediaEntityType;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PresignUploadRequest(
		@NotNull(message = "Informe o tipo de entidade")
		MediaEntityType entityType,

		@NotNull(message = "Informe o identificador da entidade")
		UUID entityId,

		@NotBlank(message = "Informe o Content-Type da imagem")
		@Size(max = 60)
		String contentType,

		@Min(value = 1, message = "Tamanho do arquivo invalido")
		@Max(value = 2097152, message = "A imagem deve ter no maximo 2 MB")
		int sizeBytes) {
}
