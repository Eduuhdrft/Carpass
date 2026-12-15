package com.carpass.service_api.domain.model;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Custo fixo mensal da oficina (ex.: aluguel, internet, salario de funcionario).
 *
 * <p>
 * Quando ativo, gera automaticamente um lancamento em {@link Expense} para o
 * mes corrente, salvo quando houver um abono ({@link FixedExpenseWaiver}) naquele
 * mes. Pode ser pausado/desativado a qualquer momento sem perder o historico de
 * meses ja lancados.
 * </p>
 */
@Entity
@Table(name = "fixed_expenses", indexes = {
		@Index(name = "idx_fixed_expenses_workshop", columnList = "workshop_id"),
		@Index(name = "idx_fixed_expenses_workshop_active", columnList = "workshop_id, active") })
public class FixedExpense extends BaseEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "workshop_id", nullable = false)
	private Workshop workshop;

	@Column(name = "description", nullable = false, length = 180)
	private String description;

	@Column(name = "amount", nullable = false, precision = 12, scale = 2)
	private BigDecimal amount;

	@Column(name = "due_day", nullable = false)
	private short dueDay;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "category_id", nullable = false)
	private ExpenseCategory category;

	@Column(name = "notes", length = 1000)
	private String notes;

	@Column(name = "active", nullable = false)
	private boolean active = true;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "created_by_id")
	private User createdBy;

	public FixedExpense() {
	}

	public Workshop getWorkshop() {
		return workshop;
	}

	public void setWorkshop(Workshop workshop) {
		this.workshop = workshop;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(BigDecimal amount) {
		this.amount = amount;
	}

	public short getDueDay() {
		return dueDay;
	}

	public void setDueDay(short dueDay) {
		this.dueDay = dueDay;
	}

	public ExpenseCategory getCategory() {
		return category;
	}

	public void setCategory(ExpenseCategory category) {
		this.category = category;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

	public boolean isActive() {
		return active;
	}

	public void setActive(boolean active) {
		this.active = active;
	}

	public User getCreatedBy() {
		return createdBy;
	}

	public void setCreatedBy(User createdBy) {
		this.createdBy = createdBy;
	}
}
