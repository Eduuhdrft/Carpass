package com.carpass.service_api.service.impl;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.carpass.service_api.config.SecurityProperties;
import com.carpass.service_api.domain.enums.WorkshopStatus;
import com.carpass.service_api.domain.model.User;
import com.carpass.service_api.domain.model.Workshop;
import com.carpass.service_api.domain.model.WorkshopMember;
import com.carpass.service_api.exception.ResourceNotFoundException;
import com.carpass.service_api.repository.UserRepository;
import com.carpass.service_api.repository.WorkshopRepository;
import com.carpass.service_api.security.PasswordResetTokenIssuer;
import com.carpass.service_api.service.AdminWorkshopService;
import com.carpass.service_api.service.WorkshopService;
import com.carpass.service_api.web.dto.admin.AdminCreateWorkshopRequest;
import com.carpass.service_api.web.dto.admin.AdminOnboardingResponse;
import com.carpass.service_api.web.dto.admin.AdminUpdateWorkshopStatusRequest;
import com.carpass.service_api.web.dto.workshop.CreateWorkshopRequest;
import com.carpass.service_api.web.dto.workshop.WorkshopResponse;

@Service
public class AdminWorkshopServiceImpl implements AdminWorkshopService {

	private static final Logger log = LoggerFactory.getLogger(AdminWorkshopServiceImpl.class);
	private static final int DEFAULT_TRIAL_DAYS = 14;

	private final UserRepository userRepository;
	private final WorkshopRepository workshopRepository;
	private final WorkshopService workshopService;
	private final PasswordEncoder passwordEncoder;
	private final PasswordResetTokenIssuer tokenIssuer;
	private final SecurityProperties securityProperties;

	public AdminWorkshopServiceImpl(UserRepository userRepository, WorkshopRepository workshopRepository,
			WorkshopService workshopService, PasswordEncoder passwordEncoder, PasswordResetTokenIssuer tokenIssuer,
			SecurityProperties securityProperties) {
		this.userRepository = userRepository;
		this.workshopRepository = workshopRepository;
		this.workshopService = workshopService;
		this.passwordEncoder = passwordEncoder;
		this.tokenIssuer = tokenIssuer;
		this.securityProperties = securityProperties;
	}

	@Override
	@Transactional
	public AdminOnboardingResponse onboard(AdminCreateWorkshopRequest request) {
		String ownerEmail = request.owner().email().trim().toLowerCase();
		boolean hasTempPassword = request.owner().temporaryPassword() != null
				&& !request.owner().temporaryPassword().isBlank();

		boolean newUser = false;
		User owner = userRepository.findByEmailIgnoreCase(ownerEmail).orElse(null);
		if (owner == null) {
			newUser = true;
			owner = new User();
			owner.setFirstName(request.owner().firstName().trim());
			owner.setLastName(request.owner().lastName() == null ? null : request.owner().lastName().trim());
			owner.setEmail(ownerEmail);
			owner.setPhone(request.owner().phone());
			if (hasTempPassword) {
				owner.setPassword(passwordEncoder.encode(request.owner().temporaryPassword()));
				owner.setActive(true);
			} else {
				owner.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
				owner.setActive(false);
			}
			userRepository.save(owner);
		}

		WorkshopStatus status = request.status() == null ? WorkshopStatus.TRIAL : request.status();
		Instant trialEndsAt = null;
		if (status == WorkshopStatus.TRIAL) {
			int days = request.trialDays() == null ? DEFAULT_TRIAL_DAYS : request.trialDays();
			trialEndsAt = Instant.now().plus(days, ChronoUnit.DAYS);
		}

		WorkshopMember membership = workshopService.createFor(owner,
				new CreateWorkshopRequest(request.tradeName(), request.corporateName(), request.cnpj(),
						request.workshopPhone(), request.workshopEmail(), request.address()),
				request.slug(), status, trialEndsAt);

		Workshop workshop = membership.getWorkshop();
		String onboardingResetUrl = null;
		if (newUser && !hasTempPassword) {
			String rawToken = tokenIssuer.issue(owner);
			onboardingResetUrl = tokenIssuer.buildLink(rawToken);
		}

		String baseUrl = securityProperties.getFrontendBaseUrl().replaceAll("/+$", "");
		String loginUrl = baseUrl + "/" + workshop.getSlug() + "/login";

		log.info("Onboarding admin concluido: oficina={} slug={} status={} novoUsuario={}",
				workshop.getId(), workshop.getSlug(), status, newUser);

		return new AdminOnboardingResponse(WorkshopResponse.from(workshop), owner.getId(), owner.getEmail(), loginUrl,
				onboardingResetUrl);
	}

	@Override
	@Transactional(readOnly = true)
	public Page<WorkshopResponse> list(WorkshopStatus status, String search, Pageable pageable) {
		String cleanSearch = (search == null || search.isBlank()) ? null : search.trim();
		return workshopRepository.searchAdmin(status, cleanSearch, pageable).map(WorkshopResponse::from);
	}

	@Override
	@Transactional
	public WorkshopResponse updateStatus(UUID workshopId, AdminUpdateWorkshopStatusRequest request) {
		Workshop workshop = workshopRepository.findById(workshopId)
				.orElseThrow(() -> ResourceNotFoundException.of("Oficina"));

		workshop.setStatus(request.status());
		workshop.setActive(request.status() != WorkshopStatus.SUSPENDED);
		if (request.trialEndsAt() != null) {
			workshop.setTrialEndsAt(request.trialEndsAt());
		} else if (request.status() == WorkshopStatus.TRIAL && workshop.getTrialEndsAt() == null) {
			workshop.setTrialEndsAt(Instant.now().plus(DEFAULT_TRIAL_DAYS, ChronoUnit.DAYS));
		}
		workshopRepository.save(workshop);

		log.info("Status da oficina atualizado pelo admin: oficina={} status={}", workshop.getId(),
				workshop.getStatus());
		return WorkshopResponse.from(workshop);
	}
}
