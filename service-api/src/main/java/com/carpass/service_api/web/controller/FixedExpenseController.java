package com.carpass.service_api.web.controller;

import java.net.URI;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.carpass.service_api.security.RoleExpressions;
import com.carpass.service_api.service.FixedExpenseService;
import com.carpass.service_api.web.dto.expense.FixedExpenseRequest;
import com.carpass.service_api.web.dto.expense.FixedExpenseResponse;
import com.carpass.service_api.web.dto.expense.FixedExpenseStatusRequest;
import com.carpass.service_api.web.dto.expense.FixedExpenseSummaryResponse;
import com.carpass.service_api.web.dto.expense.FixedExpenseWaiveRequest;

import jakarta.validation.Valid;

/**
 * Custos fixos mensais da oficina (recorrentes, com abono mensal e pausa).
 */
@RestController
@RequestMapping("/api/v1/fixed-expenses")
@PreAuthorize(RoleExpressions.MANAGEMENT)
public class FixedExpenseController {

	private final FixedExpenseService fixedExpenseService;

	public FixedExpenseController(FixedExpenseService fixedExpenseService) {
		this.fixedExpenseService = fixedExpenseService;
	}

	@GetMapping
	public ResponseEntity<FixedExpenseSummaryResponse> list(
			@RequestParam(required = false) String month) {
		return ResponseEntity.ok(fixedExpenseService.listOverview(month));
	}

	@GetMapping("/{id}")
	public ResponseEntity<FixedExpenseResponse> findById(@PathVariable UUID id) {
		return ResponseEntity.ok(fixedExpenseService.findById(id));
	}

	@PostMapping
	public ResponseEntity<FixedExpenseResponse> create(@RequestBody @Valid FixedExpenseRequest request) {
		FixedExpenseResponse created = fixedExpenseService.create(request);
		return ResponseEntity.created(URI.create("/api/v1/fixed-expenses/" + created.id())).body(created);
	}

	@PutMapping("/{id}")
	public ResponseEntity<FixedExpenseResponse> update(@PathVariable UUID id,
			@RequestBody @Valid FixedExpenseRequest request) {
		return ResponseEntity.ok(fixedExpenseService.update(id, request));
	}

	@PatchMapping("/{id}/status")
	public ResponseEntity<FixedExpenseResponse> changeStatus(@PathVariable UUID id,
			@RequestBody @Valid FixedExpenseStatusRequest request) {
		return ResponseEntity.ok(fixedExpenseService.changeStatus(id, request));
	}

	@PostMapping("/{id}/waive")
	public ResponseEntity<FixedExpenseResponse> waive(@PathVariable UUID id,
			@RequestBody(required = false) @Valid FixedExpenseWaiveRequest request) {
		return ResponseEntity.ok(fixedExpenseService.waiveForMonth(id, request));
	}

	@PostMapping("/{id}/restore")
	public ResponseEntity<FixedExpenseResponse> restore(@PathVariable UUID id,
			@RequestBody(required = false) Map<String, String> body) {
		String month = body == null ? null : body.get("month");
		return ResponseEntity.ok(fixedExpenseService.restoreForMonth(id, month));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable UUID id) {
		fixedExpenseService.delete(id);
		return ResponseEntity.noContent().build();
	}
}
