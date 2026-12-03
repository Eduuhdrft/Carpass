package com.carpass.service_api.web.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.carpass.service_api.domain.model.Workshop;
import com.carpass.service_api.exception.ResourceNotFoundException;
import com.carpass.service_api.repository.WorkshopRepository;
import com.carpass.service_api.web.dto.workshop.PublicWorkshopResponse;

/**
 * Dados publicos de branding da oficina por slug (nome e logo na tela de login).
 */
@RestController
@RequestMapping("/api/v1/public/workshops")
public class PublicWorkshopController {

	private final WorkshopRepository workshopRepository;

	public PublicWorkshopController(WorkshopRepository workshopRepository) {
		this.workshopRepository = workshopRepository;
	}

	@GetMapping("/{slug}")
	public ResponseEntity<PublicWorkshopResponse> getBySlug(@PathVariable String slug) {
		String normalized = slug == null ? "" : slug.trim().toLowerCase(java.util.Locale.ROOT);
		Workshop workshop = workshopRepository.findBySlug(normalized)
				.orElseThrow(() -> ResourceNotFoundException.of("Oficina"));
		return ResponseEntity.ok(PublicWorkshopResponse.from(workshop));
	}
}
