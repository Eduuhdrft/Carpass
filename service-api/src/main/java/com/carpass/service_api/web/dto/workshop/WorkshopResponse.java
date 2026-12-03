package com.carpass.service_api.web.dto.workshop;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

import com.carpass.service_api.domain.enums.WorkshopStatus;
import com.carpass.service_api.domain.model.Workshop;
import com.carpass.service_api.web.dto.common.AddressResponse;

/**
 * Dados da oficina.
 */
public record WorkshopResponse(UUID id, String tradeName, String slug, String corporateName, String cnpj, String phone,
		String email, String logoUrl, AddressResponse address, boolean active, WorkshopStatus status,
		Instant trialEndsAt, boolean managerCanSeeFinance, Integer autoCloseOpenOrdersHours, LocalDateTime createdAt,
		UUID ownerId) {

	public static WorkshopResponse from(Workshop workshop) {
		return new WorkshopResponse(workshop.getId(), workshop.getTradeName(), workshop.getSlug(),
				workshop.getCorporateName(), workshop.getCnpj(), workshop.getPhone(), workshop.getEmail(),
				workshop.getLogoUrl(), AddressResponse.from(workshop.getAddress()), workshop.isActive(),
				workshop.getStatus(), workshop.getTrialEndsAt(), workshop.isManagerCanSeeFinance(),
				workshop.getAutoCloseOpenOrdersHours(), workshop.getCreatedAt(),
				workshop.getOwner() == null ? null : workshop.getOwner().getId());
	}
}
