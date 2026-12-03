package com.carpass.service_api.web.controller;

import static org.hamcrest.Matchers.is;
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

import com.carpass.service_api.config.SecurityProperties;
import com.carpass.service_api.domain.model.User;
import com.carpass.service_api.repository.UserRepository;
import com.carpass.service_api.security.JwtService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SaasOnboardingAndPublicTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private JwtService jwtService;

	@Autowired
	private SecurityProperties securityProperties;

	@Test
	@DisplayName("Admin da plataforma faz onboarding de oficina, consulta slug publico e suspende acesso")
	void adminOnboardPublicSlugAndSuspendFlow() throws Exception {
		User admin = new User();
		admin.setFirstName("Plataforma");
		admin.setEmail("admin-" + UUID.randomUUID() + "@phyclop.com.br");
		admin.setPassword(passwordEncoder.encode("secret123"));
		admin.setActive(true);
		admin.setPlatformAdmin(true);
		userRepository.save(admin);

		String adminToken = jwtService.generateToken(admin, null);
		String ownerEmail = "dono-" + UUID.randomUUID() + "@oficina.com.br";

		String onboardBody = """
				{
				  "tradeName": "Oficina Silva Turbo",
				  "cnpj": "12345678000199",
				  "slug": "silva-turbo",
				  "status": "TRIAL",
				  "trialDays": 14,
				  "owner": {
				    "firstName": "Carlos",
				    "lastName": "Silva",
				    "email": "%s",
				    "temporaryPassword": "SenhaTemp123!"
				  }
				}
				""".formatted(ownerEmail);

		String responseJson = mockMvc.perform(post("/api/v1/admin/workshops")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content(onboardBody))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.workshop.slug", is("silva-turbo")))
				.andExpect(jsonPath("$.workshop.status", is("TRIAL")))
				.andExpect(jsonPath("$.loginUrl", is("http://localhost:4200/silva-turbo/login")))
				.andReturn()
				.getResponse()
				.getContentAsString();

		String workshopId = com.jayway.jsonpath.JsonPath.read(responseJson, "$.workshop.id");

		// Endpoint publico de branding retorna nome e slug
		mockMvc.perform(get("/api/v1/public/workshops/silva-turbo"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.tradeName", is("Oficina Silva Turbo")))
				.andExpect(jsonPath("$.accessible", is(true)));

		mockMvc.perform(get("/api/v1/public/workshops/nao-existe"))
				.andExpect(status().isNotFound());

		// Dono criado consegue logar imediatamente
		String loginBody = """
				{ "email": "%s", "password": "SenhaTemp123!" }
				""".formatted(ownerEmail);
		String loginResponse = mockMvc.perform(post("/api/v1/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(loginBody))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();

		String ownerToken = com.jayway.jsonpath.JsonPath.read(loginResponse, "$.accessToken");

		// Dono nao pode acessar rota admin
		mockMvc.perform(get("/api/v1/admin/workshops")
						.header("Authorization", "Bearer " + ownerToken))
				.andExpect(status().isForbidden());

		// Admin suspende a oficina -> dono perde acesso operacional imediatamente
		mockMvc.perform(patch("/api/v1/admin/workshops/" + workshopId + "/status")
						.header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "status": "SUSPENDED" }
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status", is("SUSPENDED")));

		mockMvc.perform(get("/api/v1/workshop")
						.header("Authorization", "Bearer " + ownerToken))
				.andExpect(status().isForbidden());
	}

	@Test
	@DisplayName("Cadastro publico /auth/register retorna 403 quando desabilitado")
	void registerBlockedWhenDisabled() throws Exception {
		boolean original = securityProperties.isPublicRegistrationEnabled();
		try {
			securityProperties.setPublicRegistrationEnabled(false);
			String validPayload = """
					{
					  "firstName": "Maria",
					  "email": "maria@oficina.com.br",
					  "password": "Password123!",
					  "tradeName": "Oficina Maria",
					  "cnpj": "11222333000181"
					}
					""";
			mockMvc.perform(post("/api/v1/auth/register")
							.contentType(MediaType.APPLICATION_JSON)
							.content(validPayload))
					.andExpect(status().isForbidden());
		} finally {
			securityProperties.setPublicRegistrationEnabled(original);
		}
	}
}
