package com.carpass.service_api.domain.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.carpass.service_api.domain.enums.PaymentMethod;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

@Entity
@Table(name = "counter_sales", indexes = {
		@Index(name = "idx_counter_sales_workshop_sold", columnList = "workshop_id, sold_at") })
public class CounterSale extends BaseEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "workshop_id", nullable = false)
	private Workshop workshop;

	@Column(name = "sale_number", insertable = false, updatable = false)
	private Long saleNumber;

	@Column(name = "customer_name", length = 150)
	private String customerName;

	@Enumerated(EnumType.STRING)
	@Column(name = "payment_method", nullable = false, length = 30)
	private PaymentMethod paymentMethod;

	@Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
	private BigDecimal totalAmount;

	@Column(name = "notes", length = 500)
	private String notes;

	@Column(name = "sold_at", nullable = false)
	private LocalDateTime soldAt;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "sold_by_id")
	private User soldBy;

	@OneToMany(mappedBy = "counterSale", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<CounterSaleItem> items = new ArrayList<>();

	public CounterSale() {
	}

	public Workshop getWorkshop() {
		return workshop;
	}

	public void setWorkshop(Workshop workshop) {
		this.workshop = workshop;
	}

	public Long getSaleNumber() {
		return saleNumber;
	}

	public String getCustomerName() {
		return customerName;
	}

	public void setCustomerName(String customerName) {
		this.customerName = customerName;
	}

	public PaymentMethod getPaymentMethod() {
		return paymentMethod;
	}

	public void setPaymentMethod(PaymentMethod paymentMethod) {
		this.paymentMethod = paymentMethod;
	}

	public BigDecimal getTotalAmount() {
		return totalAmount;
	}

	public void setTotalAmount(BigDecimal totalAmount) {
		this.totalAmount = totalAmount;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

	public LocalDateTime getSoldAt() {
		return soldAt;
	}

	public void setSoldAt(LocalDateTime soldAt) {
		this.soldAt = soldAt;
	}

	public User getSoldBy() {
		return soldBy;
	}

	public void setSoldBy(User soldBy) {
		this.soldBy = soldBy;
	}

	public List<CounterSaleItem> getItems() {
		return items;
	}

	public void addItem(CounterSaleItem item) {
		item.setCounterSale(this);
		this.items.add(item);
	}
}
