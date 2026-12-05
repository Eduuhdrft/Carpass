package com.carpass.service_api.service;

import org.springframework.data.domain.Pageable;

import com.carpass.service_api.web.dto.common.PageResponse;
import com.carpass.service_api.web.dto.part.CounterSaleRequest;
import com.carpass.service_api.web.dto.part.CounterSaleResponse;

public interface CounterSaleService {

	CounterSaleResponse register(CounterSaleRequest request);

	PageResponse<CounterSaleResponse> list(Pageable pageable);
}
