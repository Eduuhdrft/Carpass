package com.carpass.service_api.web.controller;

import java.net.URI;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.carpass.service_api.domain.enums.WorkshopStatus;
import com.carpass.service_api.security.RoleExpressions;
import com.carpass.service_api.service.AdminWorkshopService;
import com.carpass.service_api.web.dto.admin.AdminCreateWorkshopRequest;
import com.carpass.service_api.web.dto.admin.AdminOnboardingResponse;
import com.carpass.service_api.web.dto.admin.AdminUpdateWorkshopStatusRequest;
import com.carpass.service_api.web.dto.workshop.WorkshopResponse;

import jakarta.validation.Valid;

/**
 * Painel administrativo da plataforma SaaS (onboarding e gestao de oficinas).
 */
@RestController
@RequestMapping("/api/v1/admin/workshops")
@PreAuthorize(RoleExpressions.PLATFORM_ADMIN)
public class AdminWorkshopController {

	private static final int MAX_PAGE_SIZE = 50;

	private final AdminWorkshopService adminWorkshopService;

	public AdminWorkshopController(AdminWorkshopService adminWorkshopService) {
		this.adminWorkshopService = adminWorkshopService;
	}

	@PostMapping
	public ResponseEntity<AdminOnboardingResponse> onboard(@RequestBody @Valid AdminCreateWorkshopRequest request) {
		AdminOnboardingResponse response = adminWorkshopService.onboard(request);
		return ResponseEntity.created(URI.create("/api/v1/admin/workshops/" + response.workshop().id()))
				.body(response);
	}

	@GetMapping
	public ResponseEntity<Page<WorkshopResponse>> list(
			@RequestParam(required = false) WorkshopStatus status,
			@RequestParam(required = false) String search,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
		int safePage = Math.max(page, 0);
		PageRequest pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
		return ResponseEntity.ok(adminWorkshopService.list(status, search, pageable));
	}

	@PatchMapping("/{id}/status")
	public ResponseEntity<WorkshopResponse> updateStatus(@PathVariable UUID id,
			@RequestBody @Valid AdminUpdateWorkshopStatusRequest request) {
		return ResponseEntity.ok(adminWorkshopService.updateStatus(id, request));
	}
}
