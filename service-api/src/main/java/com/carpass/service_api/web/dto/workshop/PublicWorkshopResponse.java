package com.carpass.service_api.web.dto.workshop;

import com.carpass.service_api.domain.enums.WorkshopStatus;
import com.carpass.service_api.domain.model.Workshop;

/**
 * Dados publicos minimos para personalizar a tela de login e cabecalho da oficina.
 */
public record PublicWorkshopResponse(String slug, String tradeName, String logoUrl, WorkshopStatus status,
		boolean accessible) {

	public static PublicWorkshopResponse from(Workshop workshop) {
		return new PublicWorkshopResponse(workshop.getSlug(), workshop.getTradeName(), workshop.getLogoUrl(),
				workshop.getStatus(), workshop.isAccessible());
	}
}
