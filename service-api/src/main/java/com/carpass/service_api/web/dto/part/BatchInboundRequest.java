package com.carpass.service_api.web.dto.part;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BatchInboundRequest(
		@Size(max = 200)
		String reason,

		@NotEmpty(message = "Adicione ao menos uma peca para dar entrada")
		List<@Valid Item> items) {

	public record Item(
			@NotNull(message = "Informe a peca")
			UUID partId,

			@NotNull(message = "Informe a quantidade")
			@Min(value = 1, message = "A quantidade deve ser no minimo 1")
			Integer quantity,

			@DecimalMin(value = "0.00", message = "O custo nao pode ser negativo")
			BigDecimal costPrice,

			@DecimalMin(value = "0.00", message = "O preco de venda nao pode ser negativo")
			BigDecimal salePrice) {
	}
}
