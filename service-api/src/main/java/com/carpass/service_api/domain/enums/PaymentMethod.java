package com.carpass.service_api.domain.enums;

public enum PaymentMethod {
	PIX("Pix"),
	CASH("Dinheiro"),
	CREDIT_CARD("Cartão de crédito"),
	DEBIT_CARD("Cartão de débito"),
	TRANSFER("Transferência");

	private final String label;

	PaymentMethod(String label) {
		this.label = label;
	}

	public String getLabel() {
		return label;
	}
}
