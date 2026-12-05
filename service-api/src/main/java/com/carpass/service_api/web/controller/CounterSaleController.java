package com.carpass.service_api.web.controller;

import java.net.URI;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.carpass.service_api.security.RoleExpressions;
import com.carpass.service_api.service.CounterSaleService;
import com.carpass.service_api.web.dto.common.PageResponse;
import com.carpass.service_api.web.dto.part.CounterSaleRequest;
import com.carpass.service_api.web.dto.part.CounterSaleResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/counter-sales")
@PreAuthorize(RoleExpressions.ANY_STAFF)
public class CounterSaleController {

	private final CounterSaleService counterSaleService;

	public CounterSaleController(CounterSaleService counterSaleService) {
		this.counterSaleService = counterSaleService;
	}

	@GetMapping
	public ResponseEntity<PageResponse<CounterSaleResponse>> list(@PageableDefault(size = 20) Pageable pageable) {
		return ResponseEntity.ok(counterSaleService.list(pageable));
	}

	@PostMapping
	public ResponseEntity<CounterSaleResponse> register(@RequestBody @Valid CounterSaleRequest request) {
		CounterSaleResponse created = counterSaleService.register(request);
		return ResponseEntity.created(URI.create("/api/v1/counter-sales/" + created.id())).body(created);
	}
}
