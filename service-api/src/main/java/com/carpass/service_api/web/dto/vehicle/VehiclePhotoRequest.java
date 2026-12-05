package com.carpass.service_api.web.dto.vehicle;

import jakarta.validation.constraints.NotBlank;

public record VehiclePhotoRequest(
		@NotBlank(message = "Envie a imagem do veiculo")
		String imageDataUri,
		Boolean cover) {
}
