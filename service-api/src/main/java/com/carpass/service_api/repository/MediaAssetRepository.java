package com.carpass.service_api.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.carpass.service_api.domain.enums.MediaEntityType;
import com.carpass.service_api.domain.model.MediaAsset;

public interface MediaAssetRepository extends JpaRepository<MediaAsset, UUID> {

	List<MediaAsset> findByWorkshopIdAndEntityTypeAndEntityIdOrderByCreatedAtDesc(
			UUID workshopId, MediaEntityType entityType, UUID entityId);

	Optional<MediaAsset> findByIdAndWorkshopId(UUID id, UUID workshopId);

	boolean existsByObjectKey(String objectKey);
}
