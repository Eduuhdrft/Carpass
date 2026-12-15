package com.carpass.service_api.web.dto.expense;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record FixedExpenseWaiveRequest(
		@Pattern(regexp = "^\\d{4}-\\d{2}$", message = "Mes invalido (use AAAA-MM)")
		String month,

		@Size(max = 300)
		String reason) {
}
