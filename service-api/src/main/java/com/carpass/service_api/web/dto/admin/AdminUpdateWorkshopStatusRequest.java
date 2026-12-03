package com.carpass.service_api.web.dto.admin;

import java.time.Instant;

import com.carpass.service_api.domain.enums.WorkshopStatus;

import jakarta.validation.constraints.NotNull;

/**
 * Atualiza o status comercial/trial de uma oficina.
 */
public record AdminUpdateWorkshopStatusRequest(
		@NotNull(message = "Informe o status da oficina")
		WorkshopStatus status,
		Instant trialEndsAt) {
}
