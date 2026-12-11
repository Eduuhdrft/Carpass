package com.carpass.service_api.web.dto.customer;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import com.carpass.service_api.domain.enums.CustomerType;
import com.carpass.service_api.domain.model.Customer;
import com.carpass.service_api.web.dto.common.AddressResponse;

/**
 * Cliente devolvido pela API.
 */
public record CustomerResponse(UUID id, CustomerType type, String typeLabel, String name, String document, String phone,
		String email, AddressResponse address, String notes, boolean active, LocalDateTime createdAt,
		List<CustomerVehicleSummary> vehicles) {

	public CustomerResponse {
		vehicles = vehicles == null ? List.of() : List.copyOf(vehicles);
	}

	public static CustomerResponse from(Customer customer) {
		return from(customer, List.of());
	}

	public static CustomerResponse from(Customer customer, List<CustomerVehicleSummary> vehicles) {
		return new CustomerResponse(customer.getId(), customer.getType(), customer.getType().getLabel(),
				customer.getName(), customer.getDocument(), customer.getPhone(), customer.getEmail(),
				AddressResponse.from(customer.getAddress()), customer.getNotes(), customer.isActive(),
				customer.getCreatedAt(), vehicles);
	}
}
