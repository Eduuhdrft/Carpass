package com.carpass.service_api.web.dto.workorder;

import jakarta.validation.constraints.Size;

public record QuoteWhatsappRequest(
		@Size(max = 30, message = "Telefone muito longo")
		String phone) {
}
