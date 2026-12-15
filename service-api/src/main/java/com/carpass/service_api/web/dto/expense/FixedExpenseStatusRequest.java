package com.carpass.service_api.web.dto.expense;

import jakarta.validation.constraints.NotNull;

public record FixedExpenseStatusRequest(
		@NotNull(message = "Informe o status desejado")
		Boolean active,

		Boolean removeCurrentMonth) {
}
