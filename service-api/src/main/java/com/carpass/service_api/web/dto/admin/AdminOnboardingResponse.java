package com.carpass.service_api.web.dto.admin;

import java.util.UUID;

import com.carpass.service_api.web.dto.workshop.WorkshopResponse;

/**
 * Retorno do onboarding rapido com a URL personalizada da oficina.
 */
public record AdminOnboardingResponse(
		WorkshopResponse workshop,
		UUID ownerId,
		String ownerEmail,
		String loginUrl,
		String onboardingResetUrl) {
}
