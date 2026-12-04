package com.carpass.service_api.web.dto.workorder;

public record QuoteWhatsappResponse(
		String token,
		long validityHours,
		WorkOrderResponse order) {
}
