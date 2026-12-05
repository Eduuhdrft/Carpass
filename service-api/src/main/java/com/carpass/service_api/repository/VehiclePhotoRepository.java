package com.carpass.service_api.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.carpass.service_api.domain.model.VehiclePhoto;

public interface VehiclePhotoRepository extends JpaRepository<VehiclePhoto, UUID> {

	List<VehiclePhoto> findByWorkshopIdAndVehicleIdOrderByCoverDescSortOrderAscCreatedAtAsc(
			UUID workshopId, UUID vehicleId);

	Optional<VehiclePhoto> findByIdAndWorkshopIdAndVehicleId(UUID id, UUID workshopId, UUID vehicleId);

	long countByWorkshopIdAndVehicleId(UUID workshopId, UUID vehicleId);

	@Query("""
			select vp from VehiclePhoto vp
			where vp.workshop.id = :workshopId
			  and vp.vehicle.id in :vehicleIds
			  and vp.cover = true
			""")
	List<VehiclePhoto> findCoverPhotos(@Param("workshopId") UUID workshopId,
			@Param("vehicleIds") Collection<UUID> vehicleIds);
}
