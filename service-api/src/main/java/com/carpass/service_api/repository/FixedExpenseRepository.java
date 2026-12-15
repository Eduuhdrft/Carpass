package com.carpass.service_api.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.carpass.service_api.domain.model.FixedExpense;

public interface FixedExpenseRepository extends JpaRepository<FixedExpense, UUID> {

	@EntityGraph(attributePaths = { "category", "createdBy" })
	Optional<FixedExpense> findByIdAndWorkshopId(UUID id, UUID workshopId);

	@EntityGraph(attributePaths = { "category", "createdBy" })
	List<FixedExpense> findByWorkshopIdOrderByActiveDescDueDayAscDescriptionAsc(UUID workshopId);

	@EntityGraph(attributePaths = { "category", "createdBy" })
	List<FixedExpense> findByWorkshopIdAndActiveTrueOrderByDueDayAscDescriptionAsc(UUID workshopId);
}
