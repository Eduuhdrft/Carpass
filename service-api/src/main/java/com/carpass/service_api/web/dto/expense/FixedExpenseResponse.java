package com.carpass.service_api.web.dto.expense;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import com.carpass.service_api.domain.model.Expense;
import com.carpass.service_api.domain.model.FixedExpense;
import com.carpass.service_api.domain.model.FixedExpenseWaiver;
import com.carpass.service_api.domain.model.User;

public record FixedExpenseResponse(
		UUID id,
		String description,
		BigDecimal amount,
		int dueDay,
		UUID categoryId,
		String categoryName,
		String notes,
		boolean active,
		String monthStatus,
		UUID monthExpenseId,
		BigDecimal monthAmount,
		LocalDate monthExpenseDate,
		String waiverReason,
		String createdBy,
		LocalDateTime createdAt) {

	public static FixedExpenseResponse from(FixedExpense fe, Expense monthExpense, FixedExpenseWaiver waiver) {
		User author = fe.getCreatedBy();
		String status;
		if (waiver != null) {
			status = "WAIVED";
		} else if (monthExpense != null) {
			status = "LAUNCHED";
		} else if (!fe.isActive()) {
			status = "PAUSED";
		} else {
			status = "PENDING";
		}

		return new FixedExpenseResponse(
				fe.getId(),
				fe.getDescription(),
				fe.getAmount(),
				fe.getDueDay(),
				fe.getCategory().getId(),
				fe.getCategory().getName(),
				fe.getNotes(),
				fe.isActive(),
				status,
				monthExpense == null ? null : monthExpense.getId(),
				monthExpense == null ? null : monthExpense.getAmount(),
				monthExpense == null ? null : monthExpense.getExpenseDate(),
				waiver == null ? null : waiver.getReason(),
				author == null ? null : author.getFullName(),
				fe.getCreatedAt());
	}
}
