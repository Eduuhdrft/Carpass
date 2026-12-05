package com.carpass.service_api.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.carpass.service_api.domain.model.VehiclePhoto;

public interface VehiclePhotoRepository extends JpaRepository<VehiclePhoto, UUID> {

	List<VehiclePhoto> findByWorkshopIdAndVehicleIdOrderByCoverDescSortOrderAscCreatedAtAsc(
			UUID workshopId, UUID vehicleId);

	Optional<VehiclePhoto> findByIdAndWorkshopIdAndVehicleId(UUID id, UUID workshopId, UUID vehicleId);

	long countByWorkshopIdAndVehicleId(UUID workshopId, UUID vehicleId);
}
