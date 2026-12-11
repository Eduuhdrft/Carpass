package com.carpass.service_api.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import com.carpass.service_api.domain.enums.CustomerType;
import com.carpass.service_api.domain.model.Customer;
import com.carpass.service_api.domain.model.Vehicle;
import com.carpass.service_api.domain.model.VehiclePhoto;
import com.carpass.service_api.repository.CustomerRepository;
import com.carpass.service_api.repository.VehiclePhotoRepository;
import com.carpass.service_api.repository.VehicleRepository;
import com.carpass.service_api.repository.WorkshopRepository;
import com.carpass.service_api.security.CurrentUser;
import com.carpass.service_api.web.dto.common.PageResponse;
import com.carpass.service_api.web.dto.customer.CustomerResponse;

@ExtendWith(MockitoExtension.class)
class CustomerServiceImplTest {

	private static final UUID WORKSHOP_ID = UUID.randomUUID();

	@Mock
	private CustomerRepository customerRepository;

	@Mock
	private VehicleRepository vehicleRepository;

	@Mock
	private VehiclePhotoRepository vehiclePhotoRepository;

	@Mock
	private WorkshopRepository workshopRepository;

	@Mock
	private CurrentUser currentUser;

	private CustomerServiceImpl service;

	@BeforeEach
	void setUp() {
		when(currentUser.requireWorkshopId()).thenReturn(WORKSHOP_ID);
		service = new CustomerServiceImpl(customerRepository, vehicleRepository, vehiclePhotoRepository,
				workshopRepository, currentUser);
	}

	@Test
	@DisplayName("search batch-loads customer motorcycles and cover photos")
	void searchPopulatesOwnedVehiclesAndCovers() {
		UUID customerId = UUID.randomUUID();
		Customer owner = new Customer();
		ReflectionTestUtils.setField(owner, "id", customerId);
		owner.setType(CustomerType.INDIVIDUAL);
		owner.setName("Carlos Silva");
		owner.setActive(true);

		UUID otherId = UUID.randomUUID();
		Customer withoutMoto = new Customer();
		ReflectionTestUtils.setField(withoutMoto, "id", otherId);
		withoutMoto.setType(CustomerType.INDIVIDUAL);
		withoutMoto.setName("Maria Lima");
		withoutMoto.setActive(true);

		UUID motoId = UUID.randomUUID();
		Vehicle moto = new Vehicle();
		ReflectionTestUtils.setField(moto, "id", motoId);
		moto.setCustomer(owner);
		moto.setPlate("BRA2E19");
		moto.setBrand("Honda");
		moto.setModel("CB 500F");
		moto.setModelYear(2024);
		moto.setColor("Vermelha");
		moto.setActive(true);

		VehiclePhoto cover = new VehiclePhoto();
		cover.setVehicle(moto);
		cover.setImageUrl("https://cdn.example.com/cb500f.jpg");
		cover.setCover(true);

		when(customerRepository.search(eq(WORKSHOP_ID), any(), eq(true), any()))
				.thenReturn(new PageImpl<>(List.of(owner, withoutMoto), PageRequest.of(0, 20), 2));
		when(vehicleRepository.findByWorkshopIdAndCustomerIdInOrderByPlateAsc(eq(WORKSHOP_ID),
				eq(List.of(customerId, otherId))))
				.thenReturn(List.of(moto));
		when(vehiclePhotoRepository.findCoverPhotos(eq(WORKSHOP_ID), eq(List.of(motoId))))
				.thenReturn(List.of(cover));

		PageResponse<CustomerResponse> page = service.search("cb", true, PageRequest.of(0, 20));

		assertThat(page.content()).hasSize(2);
		CustomerResponse first = page.content().get(0);
		assertThat(first.vehicles()).hasSize(1);
		assertThat(first.vehicles().get(0).plate()).isEqualTo("BRA2E19");
		assertThat(first.vehicles().get(0).model()).isEqualTo("CB 500F");
		assertThat(first.vehicles().get(0).coverPhotoUrl()).isEqualTo("https://cdn.example.com/cb500f.jpg");

		CustomerResponse second = page.content().get(1);
		assertThat(second.vehicles()).isEmpty();
		verify(vehicleRepository).findByWorkshopIdAndCustomerIdInOrderByPlateAsc(WORKSHOP_ID,
				List.of(customerId, otherId));
	}

	@Test
	@DisplayName("findById includes owned motorcycles for customer detail screen")
	void findByIdPopulatesOwnedVehicles() {
		UUID customerId = UUID.randomUUID();
		Customer owner = new Customer();
		ReflectionTestUtils.setField(owner, "id", customerId);
		owner.setType(CustomerType.INDIVIDUAL);
		owner.setName("Carlos Silva");
		owner.setActive(true);

		UUID motoId = UUID.randomUUID();
		Vehicle moto = new Vehicle();
		ReflectionTestUtils.setField(moto, "id", motoId);
		moto.setCustomer(owner);
		moto.setPlate("FGH4J56");
		moto.setBrand("Yamaha");
		moto.setModel("MT-07");
		moto.setActive(true);

		when(customerRepository.findByIdAndWorkshopId(customerId, WORKSHOP_ID)).thenReturn(Optional.of(owner));
		when(vehicleRepository.findByWorkshopIdAndCustomerIdInOrderByPlateAsc(WORKSHOP_ID, List.of(customerId)))
				.thenReturn(List.of(moto));
		when(vehiclePhotoRepository.findCoverPhotos(WORKSHOP_ID, List.of(motoId))).thenReturn(List.of());

		CustomerResponse response = service.findById(customerId);

		assertThat(response.vehicles()).hasSize(1);
		assertThat(response.vehicles().get(0).brand()).isEqualTo("Yamaha");
		assertThat(response.vehicles().get(0).plate()).isEqualTo("FGH4J56");
	}
}
