package com.carpass.service_api.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.carpass.service_api.domain.enums.WorkshopStatus;
import com.carpass.service_api.domain.model.Workshop;

/**
 * Oficinas cadastradas na plataforma.
 */
public interface WorkshopRepository extends JpaRepository<Workshop, UUID> {

	boolean existsByCnpj(String cnpj);

	Optional<Workshop> findByCnpj(String cnpj);

	boolean existsBySlug(String slug);

	Optional<Workshop> findBySlug(String slug);

	@Query("""
			SELECT w FROM Workshop w
			WHERE (:status IS NULL OR w.status = :status)
			  AND (:search IS NULL OR lower(w.tradeName) LIKE lower(concat('%', :search, '%'))
			       OR lower(w.slug) LIKE lower(concat('%', :search, '%'))
			       OR w.cnpj LIKE concat('%', :search, '%'))
			""")
	Page<Workshop> searchAdmin(@Param("status") WorkshopStatus status, @Param("search") String search, Pageable pageable);

	/**
	 * Oficinas ativas que ligaram o encerramento automatico.
	 *
	 * <p>
	 * A varredura parte daqui, e nao da tabela de ordens: quem nao ligou a rotina
	 * nao e nem visitado. Com muitas oficinas e poucas com a opcao ligada, isso e
	 * a diferenca entre uma consulta e uma varredura da maior tabela do sistema a
	 * cada hora.
	 * </p>
	 */
	List<Workshop> findByActiveTrueAndAutoCloseOpenOrdersHoursNotNull();
}
