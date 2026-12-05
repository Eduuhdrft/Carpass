package com.carpass.service_api.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.carpass.service_api.domain.enums.StockMovementType;
import com.carpass.service_api.domain.model.CounterSale;
import com.carpass.service_api.domain.model.CounterSaleItem;
import com.carpass.service_api.domain.model.Part;
import com.carpass.service_api.exception.BusinessException;
import com.carpass.service_api.exception.ResourceNotFoundException;
import com.carpass.service_api.repository.CounterSaleRepository;
import com.carpass.service_api.repository.PartRepository;
import com.carpass.service_api.repository.UserRepository;
import com.carpass.service_api.repository.WorkshopRepository;
import com.carpass.service_api.security.CurrentUser;
import com.carpass.service_api.service.CounterSaleService;
import com.carpass.service_api.service.StockService;
import com.carpass.service_api.web.dto.common.PageResponse;
import com.carpass.service_api.web.dto.part.CounterSaleRequest;
import com.carpass.service_api.web.dto.part.CounterSaleResponse;

@Service
public class CounterSaleServiceImpl implements CounterSaleService {

	private final CounterSaleRepository counterSaleRepository;
	private final PartRepository partRepository;
	private final WorkshopRepository workshopRepository;
	private final UserRepository userRepository;
	private final StockService stockService;
	private final CurrentUser currentUser;

	public CounterSaleServiceImpl(CounterSaleRepository counterSaleRepository, PartRepository partRepository,
			WorkshopRepository workshopRepository, UserRepository userRepository, StockService stockService,
			CurrentUser currentUser) {
		this.counterSaleRepository = counterSaleRepository;
		this.partRepository = partRepository;
		this.workshopRepository = workshopRepository;
		this.userRepository = userRepository;
		this.stockService = stockService;
		this.currentUser = currentUser;
	}

	@Override
	@Transactional
	public CounterSaleResponse register(CounterSaleRequest request) {
		UUID workshopId = currentUser.requireWorkshopId();
		UUID userId = currentUser.requireId();

		CounterSale sale = new CounterSale();
		sale.setWorkshop(workshopRepository.getReferenceById(workshopId));
		sale.setCustomerName(blankToNull(request.customerName()));
		sale.setPaymentMethod(request.paymentMethod());
		sale.setNotes(blankToNull(request.notes()));
		sale.setSoldAt(LocalDateTime.now());
		sale.setSoldBy(userRepository.getReferenceById(userId));

		BigDecimal total = BigDecimal.ZERO;

		for (CounterSaleRequest.Item reqItem : request.items()) {
			Part part = partRepository.findByIdAndWorkshopId(reqItem.partId(), workshopId)
					.orElseThrow(() -> ResourceNotFoundException.of("Peca"));
			if (!part.isActive()) {
				throw new BusinessException("A peca '" + part.getName() + "' esta inativa.");
			}

			BigDecimal unitPrice = reqItem.unitPrice() != null ? reqItem.unitPrice() : part.getSalePrice();
			if (unitPrice == null) {
				throw new BusinessException("Informe o preco unitario para '" + part.getName() + "'.");
			}

			BigDecimal itemTotal = unitPrice.multiply(BigDecimal.valueOf(reqItem.quantity()))
					.setScale(2, RoundingMode.HALF_UP);

			CounterSaleItem item = new CounterSaleItem();
			item.setPart(part);
			item.setPartName(part.getName());
			item.setPartCode(part.getCode());
			item.setQuantity(reqItem.quantity());
			item.setUnitPrice(unitPrice);
			item.setTotalPrice(itemTotal);
			sale.addItem(item);

			total = total.add(itemTotal);

			stockService.register(part, StockMovementType.OUTBOUND, reqItem.quantity(),
					"Venda rapida de balcao (" + request.paymentMethod().getLabel() + ")", null);
		}

		sale.setTotalAmount(total.setScale(2, RoundingMode.HALF_UP));
		CounterSale saved = counterSaleRepository.saveAndFlush(sale);
		return CounterSaleResponse.from(saved);
	}

	@Override
	@Transactional(readOnly = true)
	public PageResponse<CounterSaleResponse> list(Pageable pageable) {
		return PageResponse.from(
				counterSaleRepository.findByWorkshopIdOrderBySoldAtDesc(currentUser.requireWorkshopId(), pageable),
				CounterSaleResponse::from);
	}

	private String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}
}
