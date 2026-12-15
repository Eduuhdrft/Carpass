package com.carpass.service_api.service;

import java.util.UUID;

import com.carpass.service_api.web.dto.expense.FixedExpenseRequest;
import com.carpass.service_api.web.dto.expense.FixedExpenseResponse;
import com.carpass.service_api.web.dto.expense.FixedExpenseStatusRequest;
import com.carpass.service_api.web.dto.expense.FixedExpenseSummaryResponse;
import com.carpass.service_api.web.dto.expense.FixedExpenseWaiveRequest;

public interface FixedExpenseService {

	void ensureCurrentMonthSynced(UUID workshopId);

	FixedExpenseSummaryResponse listOverview(String month);

	FixedExpenseResponse findById(UUID id);

	FixedExpenseResponse create(FixedExpenseRequest request);

	FixedExpenseResponse update(UUID id, FixedExpenseRequest request);

	FixedExpenseResponse changeStatus(UUID id, FixedExpenseStatusRequest request);

	FixedExpenseResponse waiveForMonth(UUID id, FixedExpenseWaiveRequest request);

	FixedExpenseResponse restoreForMonth(UUID id, String month);

	void delete(UUID id);
}
