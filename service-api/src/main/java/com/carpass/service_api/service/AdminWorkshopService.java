package com.carpass.service_api.service;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.carpass.service_api.domain.enums.WorkshopStatus;
import com.carpass.service_api.web.dto.admin.AdminCreateWorkshopRequest;
import com.carpass.service_api.web.dto.admin.AdminOnboardingResponse;
import com.carpass.service_api.web.dto.admin.AdminUpdateWorkshopStatusRequest;
import com.carpass.service_api.web.dto.workshop.WorkshopResponse;

public interface AdminWorkshopService {

	AdminOnboardingResponse onboard(AdminCreateWorkshopRequest request);

	Page<WorkshopResponse> list(WorkshopStatus status, String search, Pageable pageable);

	WorkshopResponse updateStatus(UUID workshopId, AdminUpdateWorkshopStatusRequest request);
}
