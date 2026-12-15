package com.carpass.service_api.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.carpass.service_api.domain.model.FixedExpenseWaiver;

public interface FixedExpenseWaiverRepository extends JpaRepository<FixedExpenseWaiver, UUID> {

	List<FixedExpenseWaiver> findByWorkshopIdAndCompetenceMonth(UUID workshopId, String competenceMonth);

	Optional<FixedExpenseWaiver> findByWorkshopIdAndFixedExpenseIdAndCompetenceMonth(UUID workshopId,
			UUID fixedExpenseId, String competenceMonth);

	void deleteByFixedExpenseId(UUID fixedExpenseId);
}
