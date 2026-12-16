package com.receiptanalyzer;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import com.receiptanalyzer.ai.entity.AiDailyUsage;
import com.receiptanalyzer.ai.repository.AiDailyUsageRepository;
import com.receiptanalyzer.ai.service.AiUsageService;
import com.receiptanalyzer.shared.exception.BusinessException;
import com.receiptanalyzer.user.entity.User;
import com.receiptanalyzer.user.repository.UserRepository;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.ai.daily-quota-per-user=2")
@AutoConfigureMockMvc
class ReceiptAnalyzerApiApplicationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private JwtEncoder jwtEncoder;

	@Autowired
	private JwtDecoder jwtDecoder;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private AiDailyUsageRepository aiDailyUsageRepository;

	@Autowired
	private AiUsageService aiUsageService;

	@Test
	void contextLoads() {
	}

	@Test
	void persistsAndEnforcesTheDailyAiQuotaPerUser() {
		String email = "quota-" + System.nanoTime() + "@example.com";
		User user = new User();
		user.setFullName("Quota User");
		user.setEmail(email);
		user.setPasswordHash("test-password-hash");
		userRepository.saveAndFlush(user);

		aiUsageService.consumeDailyRequest(email);
		aiUsageService.consumeDailyRequest(email);

		assertThrows(
				BusinessException.class,
				() -> aiUsageService.consumeDailyRequest(email));
		AiDailyUsage usage = aiDailyUsageRepository.findByUser_IdAndUsageDate(
				user.getId(),
				java.time.LocalDate.now(java.time.ZoneId.of("America/Lima")))
				.orElseThrow();
		org.junit.jupiter.api.Assertions.assertEquals(2, usage.getRequestCount());
	}

	@Test
	void authEndpointsAreIncludedInOpenApiDocument() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.paths['/v1/auth/register']").exists())
				.andExpect(jsonPath("$.paths['/v1/auth/login']").exists())
				.andExpect(jsonPath("$.paths['/v1/auth/verify-email']").exists())
				.andExpect(jsonPath("$.paths['/v1/auth/forgot-password']").exists())
				.andExpect(jsonPath("$.paths['/v1/auth/reset-password']").exists())
				.andExpect(jsonPath("$.paths['/v1/auth/register'].post.security").doesNotExist())
				.andExpect(jsonPath("$.paths['/v1/auth/login'].post.security").doesNotExist())
				.andExpect(jsonPath("$.paths['/v1/receipts'].get.security[0].bearerAuth").exists())
				.andExpect(jsonPath("$.paths['/v1/receipts/{id}'].get.security[0].bearerAuth").exists())
				.andExpect(jsonPath("$.paths['/v1/receipts/history'].get.security[0].bearerAuth").exists())
				.andExpect(jsonPath("$.paths['/v1/receipts/statistics'].get.security[0].bearerAuth").exists())
				.andExpect(jsonPath("$.paths['/v1/receipts'].post.security[0].bearerAuth").exists())
				.andExpect(jsonPath("$.paths['/v1/receipts/{receiptId}/products'].get.security[0].bearerAuth")
						.exists())
				.andExpect(jsonPath("$.paths['/v1/users/me'].get.security[0].bearerAuth").exists())
				.andExpect(jsonPath("$.components.securitySchemes.bearerAuth.type").value("http"))
				.andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
				.andExpect(jsonPath("$.components.securitySchemes.bearerAuth.bearerFormat").value("JWT"));
	}

	@Test
	void swaggerUiAndOpenApiDocumentArePublic() throws Exception {
		mockMvc.perform(get("/swagger-ui/index.html"))
				.andExpect(status().isOk());

		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk());
	}

	@Test
	void healthCheckIsPublicAndOnlyPostAuthRoutesAreAnonymous() throws Exception {
		mockMvc.perform(get("/health"))
				.andExpect(status().isOk());

		mockMvc.perform(put("/v1/auth/login"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void emailActionEndpointsArePublicAndDoNotConfirmUnknownRecoveryAddresses() throws Exception {
		mockMvc.perform(post("/v1/auth/forgot-password")
						.contentType(APPLICATION_JSON)
						.content("""
								{"email":"unknown-%s@example.com"}
								""".formatted(System.nanoTime())))
				.andExpect(status().isAccepted())
				.andExpect(jsonPath("$.message")
						.value("Si el correo está asociado a una cuenta, recibirás instrucciones para recuperar el acceso."));

		mockMvc.perform(post("/v1/auth/verify-email")
						.contentType(APPLICATION_JSON)
						.content("""
								{"token":"not-a-valid-token"}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("El enlace de verificación no es válido o ya venció."));

		mockMvc.perform(post("/v1/auth/reset-password")
						.contentType(APPLICATION_JSON)
						.content("""
								{"token":"not-a-valid-token","password":"StrongPass123!"}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("El enlace no es válido o ya venció. Solicita uno nuevo."));
	}

	@Test
	void receiptsProductsAndUsersRequireJwt() throws Exception {
		mockMvc.perform(get("/v1/receipts"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get("/v1/receipts/history"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get("/v1/receipts/statistics"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get("/v1/receipts/1/products"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get("/v1/users/me"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void invalidJwtIsRejectedAndMissingClientRoleReturnsForbidden() throws Exception {
		mockMvc.perform(get("/v1/users/me")
						.header("Authorization", "Bearer not-a-valid-jwt"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.status").value(401));

		Instant now = Instant.now();
		String tokenWithoutRole = jwtEncoder.encode(JwtEncoderParameters.from(
				JwsHeader.with(MacAlgorithm.HS256).build(),
				JwtClaimsSet.builder()
						.subject("no-role@example.com")
						.issuedAt(now)
						.expiresAt(now.plusSeconds(60))
						.build()))
				.getTokenValue();

		mockMvc.perform(get("/v1/users/me")
						.header("Authorization", "Bearer " + tokenWithoutRole))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.status").value(403));
	}

	@Test
	void jwtDecoderRejectsExpiredToken() {
		Instant now = Instant.now();
		String expiredToken = jwtEncoder.encode(JwtEncoderParameters.from(
				JwsHeader.with(MacAlgorithm.HS256).build(),
				JwtClaimsSet.builder()
						.subject("expired@example.com")
						.issuedAt(now.minusSeconds(120))
						.expiresAt(now.minusSeconds(60))
						.build()))
				.getTokenValue();

		assertThrows(JwtValidationException.class, () -> jwtDecoder.decode(expiredToken));
	}

	@Test
	void publicLoginIssuesJwtThatAuthenticatesProtectedEndpoints() throws Exception {
		String email = "jwt-" + System.nanoTime() + "@gmail.com";
		String password = "StrongPass123!";
		String registerRequest = """
				{"fullName":"JWT Client","email":"%s","password":"%s"}
				""".formatted(email, password);
		mockMvc.perform(post("/v1/auth/register")
						.contentType(APPLICATION_JSON)
						.content(registerRequest))
				.andExpect(status().isCreated());

		String loginRequest = """
				{"email":"%s","password":"%s"}
				""".formatted(email, password);
		String token = mockMvc.perform(post("/v1/auth/login")
						.contentType(APPLICATION_JSON)
						.content(loginRequest))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.tokenType").value("Bearer"))
				.andReturn()
				.getResponse()
				.getContentAsString();
		String accessToken = objectMapper.readTree(token)
				.path("data")
				.path("accessToken")
				.asString();

		mockMvc.perform(get("/v1/users/me")
						.header("Authorization", "Bearer " + accessToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.email").value(email));

		mockMvc.perform(post("/v1/auth/login")
						.contentType(APPLICATION_JSON)
						.content("""
								{"email":"%s","password":"IncorrectPass123!"}
								""".formatted(email)))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.status").value(401));
	}

	@Test
	void registerEndpointIsPublicAndReturnsCreatedClientWithoutPassword() throws Exception {
		String email = "client-" + System.nanoTime() + "@gmail.com";
		String request = """
				{"fullName":"Receipt Client","email":"%s","password":"StrongPass123!"}
				""".formatted(email);

		mockMvc.perform(post("/v1/auth/register")
						.contentType(APPLICATION_JSON)
						.content(request))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.email").value(email))
				.andExpect(jsonPath("$.data.role").value("CLIENTE"))
				.andExpect(jsonPath("$.data.passwordHash").doesNotExist());
	}

}
