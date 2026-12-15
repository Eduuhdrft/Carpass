package com.carpass.service_api.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Registro de abono/dispensa de um {@link FixedExpense} em um mes especifico
 * (formato {@code yyyy-MM}). Impede o relancamento automatico naquele mes sem
 * desativar os meses seguintes.
 */
@Entity
@Table(name = "fixed_expense_waivers", uniqueConstraints = {
		@UniqueConstraint(name = "uk_fixed_expense_waivers", columnNames = { "fixed_expense_id",
				"competence_month" }) }, indexes = {
						@Index(name = "idx_fixed_waivers_workshop_month", columnList = "workshop_id, competence_month") })
public class FixedExpenseWaiver extends BaseEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "workshop_id", nullable = false)
	private Workshop workshop;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "fixed_expense_id", nullable = false)
	private FixedExpense fixedExpense;

	@Column(name = "competence_month", nullable = false, length = 7)
	private String competenceMonth;

	@Column(name = "reason", length = 300)
	private String reason;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "created_by_id")
	private User createdBy;

	public FixedExpenseWaiver() {
	}

	public Workshop getWorkshop() {
		return workshop;
	}

	public void setWorkshop(Workshop workshop) {
		this.workshop = workshop;
	}

	public FixedExpense getFixedExpense() {
		return fixedExpense;
	}

	public void setFixedExpense(FixedExpense fixedExpense) {
		this.fixedExpense = fixedExpense;
	}

	public String getCompetenceMonth() {
		return competenceMonth;
	}

	public void setCompetenceMonth(String competenceMonth) {
		this.competenceMonth = competenceMonth;
	}

	public String getReason() {
		return reason;
	}

	public void setReason(String reason) {
		this.reason = reason;
	}

	public User getCreatedBy() {
		return createdBy;
	}

	public void setCreatedBy(User createdBy) {
		this.createdBy = createdBy;
	}
}
