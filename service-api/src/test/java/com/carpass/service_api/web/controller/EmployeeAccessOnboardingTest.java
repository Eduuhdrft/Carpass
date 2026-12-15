package com.carpass.service_api.web.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import com.carpass.service_api.domain.model.User;
import com.carpass.service_api.domain.model.WorkshopMember;
import com.carpass.service_api.repository.UserRepository;
import com.carpass.service_api.security.JwtService;
import com.carpass.service_api.service.WorkshopService;
import com.carpass.service_api.web.dto.workshop.CreateWorkshopRequest;
import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class EmployeeAccessOnboardingTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private WorkshopService workshopService;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private JwtService jwtService;

	@Autowired
	private TemplateEngine templateEngine;

	@Test
	@DisplayName("Colaborador criado com senha temporaria fica bloqueado ate cadastrar a senha definitiva")
	void temporaryPasswordForcesFirstPasswordChangeAndUnlocksAccess() throws Exception {
		User owner = new User();
		owner.setFirstName("Marcos");
		owner.setLastName("Oliveira");
		owner.setEmail("owner-" + UUID.randomUUID() + "@oficina.com.br");
		owner.setPassword(passwordEncoder.encode("OwnerPass123"));
		owner.setActive(true);
		userRepository.save(owner);

		WorkshopMember ownerMembership = workshopService.createFor(owner,
				new CreateWorkshopRequest("Apex Moto Garage", null, "44555666000177", null, null, null));
		String ownerToken = jwtService.generateToken(owner, ownerMembership);

		String mechanicEmail = "mecanico-" + UUID.randomUUID() + "@oficina.com.br";
		String createBody = """
				{
				  "name": "Lucas Ferreira",
				  "role": "MECHANIC",
				  "specialty": "Injecao Eletronica",
				  "phone": "11999998888",
				  "email": "%s"
				}
				""".formatted(mechanicEmail);

		String empJson = mockMvc.perform(post("/api/v1/employees")
						.header("Authorization", "Bearer " + ownerToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content(createBody))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.hasSystemAccess", is(false)))
				.andExpect(jsonPath("$.pendingFirstLogin", is(false)))
				.andReturn().getResponse().getContentAsString();

		String empId = JsonPath.read(empJson, "$.id");

		String accessJson = mockMvc.perform(post("/api/v1/employees/" + empId + "/access")
						.header("Authorization", "Bearer " + ownerToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "email": "%s" }
								""".formatted(mechanicEmail)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.hasSystemAccess", is(true)))
				.andExpect(jsonPath("$.pendingFirstLogin", is(true)))
				.andExpect(jsonPath("$.temporaryPassword", matchesPattern("^Phy-[A-Z2-9]{8}$")))
				.andReturn().getResponse().getContentAsString();

		String tempPassword = JsonPath.read(accessJson, "$.temporaryPassword");

		// Reenviar gera uma nova senha temporaria enquanto pendente
		String resendJson = mockMvc.perform(post("/api/v1/employees/" + empId + "/access/resend")
						.header("Authorization", "Bearer " + ownerToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.pendingFirstLogin", is(true)))
				.andExpect(jsonPath("$.temporaryPassword", matchesPattern("^Phy-[A-Z2-9]{8}$")))
				.andReturn().getResponse().getContentAsString();

		String latestTempPassword = JsonPath.read(resendJson, "$.temporaryPassword");

		// Login com senha temporaria indica mustChangePassword=true
		String loginJson = mockMvc.perform(post("/api/v1/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "email": "%s", "password": "%s" }
								""".formatted(mechanicEmail, latestTempPassword)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.user.mustChangePassword", is(true)))
				.andExpect(jsonPath("$.user.role", is("MECHANIC")))
				.andExpect(jsonPath("$.user.workshopName", is("Apex Moto Garage")))
				.andReturn().getResponse().getContentAsString();

		String mechanicToken = JsonPath.read(loginJson, "$.accessToken");

		// Enquanto mustChangePassword=true, rotas operacionais ficam bloqueadas (403)
		mockMvc.perform(get("/api/v1/customers")
						.header("Authorization", "Bearer " + mechanicToken))
				.andExpect(status().isForbidden());

		// Recusa usar a mesma senha temporaria como definitiva
		mockMvc.perform(patch("/api/v1/me/first-password")
						.header("Authorization", "Bearer " + mechanicToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "newPassword": "%s" }
								""".formatted(latestTempPassword)))
				.andExpect(status().isBadRequest());

		// Define senha definitiva
		mockMvc.perform(patch("/api/v1/me/first-password")
						.header("Authorization", "Bearer " + mechanicToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "newPassword": "MinhaSenhaForte99" }
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.mustChangePassword", is(false)))
				.andExpect(jsonPath("$.role", is("MECHANIC")));

		// Agora rota de oficina autorizada para MECHANIC passa com 200 OK
		mockMvc.perform(get("/api/v1/customers")
						.header("Authorization", "Bearer " + mechanicToken))
				.andExpect(status().isOk());

		// Mecanico tambem pode cadastrar cliente, moto e abrir OS
		String createdCustomerJson = mockMvc.perform(post("/api/v1/customers")
						.header("Authorization", "Bearer " + mechanicToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "type": "INDIVIDUAL", "name": "Cliente do Mecanico", "phone": "11999990000" }
								"""))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();

		String customerId = JsonPath.read(createdCustomerJson, "$.id");
		mockMvc.perform(post("/api/v1/vehicles")
						.header("Authorization", "Bearer " + mechanicToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "customerId": "%s",
								  "plate": "MEC1A23",
								  "brand": "Honda",
								  "model": "CG 160 Titan",
								  "manufactureYear": 2024,
								  "modelYear": 2024
								}
								""".formatted(customerId)))
				.andExpect(status().isCreated());

		// Mas rota de financeiro continua bloqueada para MECHANIC
		mockMvc.perform(get("/api/v1/finance/periods")
						.header("Authorization", "Bearer " + mechanicToken))
				.andExpect(status().isForbidden());

		// Nao permite reenviar senha temporaria apos o colaborador definir a senha definitiva
		mockMvc.perform(post("/api/v1/employees/" + empId + "/access/resend")
						.header("Authorization", "Bearer " + ownerToken))
				.andExpect(status().isBadRequest());

		assertThat(tempPassword).isNotBlank();
	}

	@Test
	@DisplayName("Templates de e-mail PhyPass renderizam sem erro com dados da oficina e senha temporaria")
	void rendersPhyPassInviteAndAccessTemplatesCleanly() {
		Context inviteCtx = new Context();
		inviteCtx.setVariable("name", "Lucas Ferreira");
		inviteCtx.setVariable("loginEmail", "lucas@oficina.com.br");
		inviteCtx.setVariable("workshopName", "Apex Moto Garage");
		inviteCtx.setVariable("roleLabel", "Mecanico");
		inviteCtx.setVariable("temporaryPassword", "Phy-7K4M9R2X");
		inviteCtx.setVariable("loginLink", "https://phy.phyclop.com.br/entrar");
		inviteCtx.setVariable("setPasswordLink", "https://phy.phyclop.com.br/definir-senha?token=abc");
		inviteCtx.setVariable("validityMinutes", 30L);

		String inviteHtml = templateEngine.process("email/account-invite", inviteCtx);
		assertThat(inviteHtml)
				.contains("PhyPass")
				.contains("Apex Moto Garage")
				.contains("Mecanico")
				.contains("lucas@oficina.com.br")
				.contains("Phy-7K4M9R2X")
				.contains("https://phy.phyclop.com.br/entrar")
				.doesNotContain("CarPass")
				.doesNotContain("#6c3ce0");

		Context grantedCtx = new Context();
		grantedCtx.setVariable("name", "Lucas Ferreira");
		grantedCtx.setVariable("loginEmail", "lucas@oficina.com.br");
		grantedCtx.setVariable("workshopName", "Apex Moto Garage");
		grantedCtx.setVariable("roleLabel", "Atendente");
		grantedCtx.setVariable("loginLink", "https://phy.phyclop.com.br/entrar");

		String grantedHtml = templateEngine.process("email/workshop-access-granted", grantedCtx);
		assertThat(grantedHtml)
				.contains("PhyPass")
				.contains("Apex Moto Garage")
				.contains("Atendente")
				.doesNotContain("CarPass");
	}
}
