package com.carpass.service_api.web.controller;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.carpass.service_api.domain.enums.MediaEntityType;
import com.carpass.service_api.security.RoleExpressions;
import com.carpass.service_api.service.MediaService;
import com.carpass.service_api.web.dto.media.ConfirmMediaRequest;
import com.carpass.service_api.web.dto.media.MediaAssetResponse;
import com.carpass.service_api.web.dto.media.PresignUploadRequest;
import com.carpass.service_api.web.dto.media.PresignUploadResponse;

import jakarta.validation.Valid;

/**
 * Gerenciamento de fotos (OS, pecas, logo da oficina) via Cloudflare R2.
 */
@RestController
@RequestMapping("/api/v1/media")
@PreAuthorize(RoleExpressions.ANY_STAFF)
public class MediaController {

	private final MediaService mediaService;

	public MediaController(MediaService mediaService) {
		this.mediaService = mediaService;
	}

	@PostMapping("/presign")
	public ResponseEntity<PresignUploadResponse> presign(@RequestBody @Valid PresignUploadRequest request) {
		return ResponseEntity.ok(mediaService.presign(request));
	}

	@PostMapping
	public ResponseEntity<MediaAssetResponse> confirm(@RequestBody @Valid ConfirmMediaRequest request) {
		MediaAssetResponse saved = mediaService.confirm(request);
		return ResponseEntity.created(URI.create("/api/v1/media/" + saved.id())).body(saved);
	}

	@GetMapping
	public ResponseEntity<List<MediaAssetResponse>> list(
			@RequestParam MediaEntityType entityType,
			@RequestParam UUID entityId) {
		return ResponseEntity.ok(mediaService.list(entityType, entityId));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable UUID id) {
		mediaService.delete(id);
		return ResponseEntity.noContent().build();
	}
}
