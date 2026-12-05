package com.carpass.service_api.web.dto.part;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import com.carpass.service_api.domain.enums.PaymentMethod;
import com.carpass.service_api.domain.model.CounterSale;
import com.carpass.service_api.domain.model.CounterSaleItem;

public record CounterSaleResponse(
		UUID id,
		Long saleNumber,
		String customerName,
		PaymentMethod paymentMethod,
		String paymentMethodLabel,
		BigDecimal totalAmount,
		String notes,
		LocalDateTime soldAt,
		List<Item> items) {

	public record Item(
			UUID id,
			UUID partId,
			String partName,
			String partCode,
			Integer quantity,
			BigDecimal unitPrice,
			BigDecimal totalPrice) {

		public static Item from(CounterSaleItem item) {
			return new Item(item.getId(), item.getPart().getId(), item.getPartName(), item.getPartCode(),
					item.getQuantity(), item.getUnitPrice(), item.getTotalPrice());
		}
	}

	public static CounterSaleResponse from(CounterSale sale) {
		return new CounterSaleResponse(
				sale.getId(),
				sale.getSaleNumber(),
				sale.getCustomerName(),
				sale.getPaymentMethod(),
				sale.getPaymentMethod().getLabel(),
				sale.getTotalAmount(),
				sale.getNotes(),
				sale.getSoldAt(),
				sale.getItems().stream().map(Item::from).toList());
	}
}
