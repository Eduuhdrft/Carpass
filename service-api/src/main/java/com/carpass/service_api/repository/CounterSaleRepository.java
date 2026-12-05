package com.carpass.service_api.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.carpass.service_api.domain.model.CounterSale;
import com.carpass.service_api.repository.projection.MonthlyAmount;

public interface CounterSaleRepository extends JpaRepository<CounterSale, UUID> {

	@EntityGraph(attributePaths = { "items" })
	Page<CounterSale> findByWorkshopIdOrderBySoldAtDesc(UUID workshopId, Pageable pageable);

	@Query("""
			select new com.carpass.service_api.repository.projection.MonthlyAmount(
			           year(c.soldAt), month(c.soldAt), sum(c.totalAmount), count(c))
			from CounterSale c
			where c.workshop.id = :workshopId
			  and c.soldAt between :from and :to
			group by year(c.soldAt), month(c.soldAt)
			order by year(c.soldAt), month(c.soldAt)
			""")
	List<MonthlyAmount> sumRevenueByMonth(@Param("workshopId") UUID workshopId,
			@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

	@Query("""
			select distinct year(c.soldAt)
			from CounterSale c
			where c.workshop.id = :workshopId
			""")
	List<Integer> findYearsWithRevenue(@Param("workshopId") UUID workshopId);
}
