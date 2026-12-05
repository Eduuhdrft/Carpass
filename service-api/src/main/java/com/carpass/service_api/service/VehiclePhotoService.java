package com.carpass.service_api.service;

import java.util.List;
import java.util.UUID;

import com.carpass.service_api.web.dto.vehicle.VehiclePhotoRequest;
import com.carpass.service_api.web.dto.vehicle.VehiclePhotoResponse;

public interface VehiclePhotoService {

	List<VehiclePhotoResponse> list(UUID vehicleId);

	VehiclePhotoResponse add(UUID vehicleId, VehiclePhotoRequest request);

	VehiclePhotoResponse setCover(UUID vehicleId, UUID photoId);

	void delete(UUID vehicleId, UUID photoId);
}
