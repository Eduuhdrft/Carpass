package com.carpass.service_api.web.dto.part;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import com.carpass.service_api.domain.enums.PaymentMethod;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CounterSaleRequest(
		@Size(max = 150)
		String customerName,

		@NotNull(message = "Informe a forma de pagamento")
		PaymentMethod paymentMethod,

		@Size(max = 500)
		String notes,

		@NotEmpty(message = "Adicione ao menos uma peca na venda")
		List<@Valid Item> items) {

	public record Item(
			@NotNull(message = "Informe a peca")
			UUID partId,

			@NotNull(message = "Informe a quantidade")
			@Min(value = 1, message = "A quantidade deve ser no minimo 1")
			Integer quantity,

			@DecimalMin(value = "0.00", message = "O preco unitario nao pode ser negativo")
			BigDecimal unitPrice) {
	}
}
