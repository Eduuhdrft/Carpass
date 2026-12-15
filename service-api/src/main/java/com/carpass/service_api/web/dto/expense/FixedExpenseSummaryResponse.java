package com.carpass.service_api.web.dto.expense;

import java.math.BigDecimal;
import java.util.List;

public record FixedExpenseSummaryResponse(
		String month,
		String monthLabel,
		BigDecimal activeMonthlyTotal,
		BigDecimal launchedMonthlyTotal,
		long launchedCount,
		long waivedCount,
		long pausedCount,
		List<FixedExpenseResponse> items) {
}
