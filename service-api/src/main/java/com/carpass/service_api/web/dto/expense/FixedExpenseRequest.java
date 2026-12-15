package com.carpass.service_api.web.dto.expense;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Cadastro e edicao de custo fixo mensal.
 */
public record FixedExpenseRequest(

		@NotBlank(message = "Informe a descricao do custo fixo")
		@Size(max = 180)
		String description,

		@NotNull(message = "Informe o valor mensal")
		@DecimalMin(value = "0.01", message = "O valor precisa ser maior que zero")
		@Digits(integer = 10, fraction = 2, message = "Valor invalido")
		BigDecimal amount,

		@NotNull(message = "Informe o dia de vencimento")
		@Min(value = 1, message = "Dia deve ficar entre 1 e 31")
		@Max(value = 31, message = "Dia deve ficar entre 1 e 31")
		Integer dueDay,

		@NotNull(message = "Escolha a categoria da despesa")
		UUID categoryId,

		@Size(max = 1000)
		String notes,

		Boolean launchCurrentMonth,
		Boolean updateCurrentMonth) {
}
