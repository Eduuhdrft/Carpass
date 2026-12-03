package com.carpass.service_api.web.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.carpass.service_api.domain.enums.Role;
import com.carpass.service_api.domain.model.User;
import com.carpass.service_api.domain.model.Workshop;
import com.carpass.service_api.domain.model.WorkshopMember;
import com.carpass.service_api.repository.UserRepository;
import com.carpass.service_api.repository.WorkshopMemberRepository;
import com.carpass.service_api.repository.WorkshopRepository;
import com.carpass.service_api.security.JwtService;
import com.carpass.service_api.service.R2StorageService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MediaControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private WorkshopRepository workshopRepository;

	@Autowired
	private WorkshopMemberRepository memberRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private JwtService jwtService;

	@MockBean
	private R2StorageService r2StorageService;

	@Test
	@DisplayName("Presign, confirmacao, listagem e remocao de logo via R2 respeitando tenant, MIME e traversal")
	void presignConfirmListAndDeleteFlow() throws Exception {
		User user = new User();
		user.setFirstName("Joao");
		user.setEmail("joao-" + UUID.randomUUID() + "@oficina.com");
		user.setPassword(passwordEncoder.encode("secret123"));
		user.setActive(true);
		userRepository.save(user);

		Workshop workshop = new Workshop();
		workshop.setTradeName("Auto Center Joao");
		workshop.setCnpj("98765432000110");
		workshop.setActive(true);
		workshop.setOwner(user);
		workshopRepository.save(workshop);

		WorkshopMember member = new WorkshopMember();
		member.setUser(user);
		member.setWorkshop(workshop);
		member.setRole(Role.OWNER);
		member.setActive(true);
		memberRepository.save(member);

		String token = jwtService.generateToken(user, member);

		when(r2StorageService.createPresignedPutUrl(anyString(), anyString(), anyLong()))
				.thenReturn("https://r2.example.com/presigned-put");
		when(r2StorageService.verifyObjectAndGetSize(anyString(), anyInt()))
				.thenReturn(120000);
		when(r2StorageService.buildPublicUrl(anyString()))
				.thenAnswer(inv -> "https://media.phyclop.com.br/" + inv.getArgument(0));
		when(r2StorageService.getPresignExpirationSeconds()).thenReturn(300L);

		// MIME proibido (SVG) deve falhar
		mockMvc.perform(post("/api/v1/media/presign")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "entityType": "WORKSHOP_LOGO",
								  "entityId": "%s",
								  "contentType": "image/svg+xml",
								  "sizeBytes": 1024
								}
								""".formatted(workshop.getId())))
				.andExpect(status().isBadRequest());

		// Cross-tenant (outro workshopId) deve retornar 404
		mockMvc.perform(post("/api/v1/media/presign")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "entityType": "WORKSHOP_LOGO",
								  "entityId": "%s",
								  "contentType": "image/webp",
								  "sizeBytes": 120000
								}
								""".formatted(UUID.randomUUID())))
				.andExpect(status().isNotFound());

		// Presign valido
		String presignRes = mockMvc.perform(post("/api/v1/media/presign")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "entityType": "WORKSHOP_LOGO",
								  "entityId": "%s",
								  "contentType": "image/webp",
								  "sizeBytes": 120000
								}
								""".formatted(workshop.getId())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.uploadUrl", is("https://r2.example.com/presigned-put")))
				.andReturn()
				.getResponse()
				.getContentAsString();

		String objectKey = com.jayway.jsonpath.JsonPath.read(presignRes, "$.objectKey");

		// Path traversal na confirmacao deve ser bloqueado (400)
		mockMvc.perform(post("/api/v1/media")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "entityType": "WORKSHOP_LOGO",
								  "entityId": "%s",
								  "objectKey": "workshops/%s/workshop_logo/%s/../evil.webp",
								  "contentType": "image/webp",
								  "sizeBytes": 120000
								}
								""".formatted(workshop.getId(), workshop.getId(), workshop.getId())))
				.andExpect(status().isBadRequest());

		// Confirmar upload
		String confirmRes = mockMvc.perform(post("/api/v1/media")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "entityType": "WORKSHOP_LOGO",
								  "entityId": "%s",
								  "objectKey": "%s",
								  "contentType": "image/webp",
								  "sizeBytes": 120000
								}
								""".formatted(workshop.getId(), objectKey)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.url", is("https://media.phyclop.com.br/" + objectKey)))
				.andReturn()
				.getResponse()
				.getContentAsString();

		String mediaId = com.jayway.jsonpath.JsonPath.read(confirmRes, "$.id");

		// Listar midias
		mockMvc.perform(get("/api/v1/media")
						.header("Authorization", "Bearer " + token)
						.param("entityType", "WORKSHOP_LOGO")
						.param("entityId", workshop.getId().toString()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)));

		// Deletar midia
		mockMvc.perform(delete("/api/v1/media/" + mediaId)
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isNoContent());
	}
}
