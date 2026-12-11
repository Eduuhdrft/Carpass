package com.carpass.service_api.web.dto.customer;

import java.util.UUID;

import com.carpass.service_api.domain.model.Vehicle;

/**
 * Resumo dos veiculos de um cliente exibido na lista e ficha do cliente.
 */
public record CustomerVehicleSummary(UUID id, String plate, String brand, String model,
		Integer modelYear, String color, boolean active, String coverPhotoUrl) {

	public static CustomerVehicleSummary from(Vehicle vehicle, String coverPhotoUrl) {
		return new CustomerVehicleSummary(vehicle.getId(), vehicle.getPlate(), vehicle.getBrand(),
				vehicle.getModel(), vehicle.getModelYear(), vehicle.getColor(), vehicle.isActive(),
				coverPhotoUrl);
	}
}
