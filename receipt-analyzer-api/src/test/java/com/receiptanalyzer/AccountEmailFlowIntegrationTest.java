package com.receiptanalyzer;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.receiptanalyzer.notification.email.ReceiptlyMailService;

@SpringBootTest(properties = {
		"app.mail.enabled=true",
		"app.public-url=http://localhost:4200"
})
@org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
class AccountEmailFlowIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ReceiptlyMailService mailService;

	@BeforeEach
	void resetMailMock() {
		reset(mailService);
	}

	@Test
	void registrationVerificationPasswordRecoveryAndResetWorkEndToEnd() throws Exception {
		String email = "account-flow-" + System.nanoTime() + "@gmail.com";
		String initialPassword = "InitialPass123!";
		String registerRequest = """
				{"fullName":"Account Flow","email":"%s","password":"%s"}
				""".formatted(email, initialPassword);

		mockMvc.perform(post("/v1/auth/register")
						.contentType(APPLICATION_JSON)
						.content(registerRequest))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.message").value(
						"Cuenta creada. Revisa tu correo para verificarla antes de iniciar sesión."));

		mockMvc.perform(post("/v1/auth/register")
						.contentType(APPLICATION_JSON)
						.content(registerRequest))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value(
						"No se pudo completar el registro. Revisa los datos o intenta iniciar sesión."));

		ArgumentCaptor<String> verificationToken = ArgumentCaptor.forClass(String.class);
		verify(mailService).sendVerificationEmail(
				eq(email),
				eq("Account Flow"),
				eq("/auth/verify-email"),
				verificationToken.capture());

		String loginRequest = """
				{"email":"%s","password":"%s"}
				""".formatted(email, initialPassword);
		mockMvc.perform(post("/v1/auth/login")
						.contentType(APPLICATION_JSON)
						.content(loginRequest))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(post("/v1/auth/verify-email")
						.contentType(APPLICATION_JSON)
						.content("""
								{"token":"%s"}
								""".formatted(verificationToken.getValue())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("Correo verificado. Ya puedes iniciar sesión."));

		mockMvc.perform(post("/v1/auth/login")
						.contentType(APPLICATION_JSON)
						.content(loginRequest))
				.andExpect(status().isOk());

		reset(mailService);
		mockMvc.perform(post("/v1/auth/forgot-password")
						.contentType(APPLICATION_JSON)
						.content("""
								{"email":"%s"}
								""".formatted(email)))
				.andExpect(status().isAccepted())
				.andExpect(jsonPath("$.message").value(
						"Si el correo está asociado a una cuenta, recibirás instrucciones para recuperar el acceso."));

		ArgumentCaptor<String> resetToken = ArgumentCaptor.forClass(String.class);
		verify(mailService).sendPasswordRecoveryEmail(
				eq(email),
				eq("Account Flow"),
				eq("/auth/reset-password"),
				resetToken.capture());

		String replacementPassword = "ReplacementPass456!";
		mockMvc.perform(post("/v1/auth/reset-password")
						.contentType(APPLICATION_JSON)
						.content("""
								{"token":"%s","password":"%s"}
								""".formatted(resetToken.getValue(), replacementPassword)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value(
						"Tu contraseña se actualizó. Ya puedes iniciar sesión."));

		mockMvc.perform(post("/v1/auth/reset-password")
						.contentType(APPLICATION_JSON)
						.content("""
								{"token":"%s","password":"AnotherPass456!"}
								""".formatted(resetToken.getValue())))
				.andExpect(status().isBadRequest());

		mockMvc.perform(post("/v1/auth/login")
						.contentType(APPLICATION_JSON)
						.content(loginRequest))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(post("/v1/auth/login")
						.contentType(APPLICATION_JSON)
						.content("""
								{"email":"%s","password":"%s"}
								""".formatted(email, replacementPassword)))
				.andExpect(status().isOk());

		verify(mailService).sendPasswordChangedConfirmation(eq(email), eq("Account Flow"));
	}

	@Test
	void publicRegistrationEndpointRejectsNonGmailAndLookalikeDomains() throws Exception {
		for (String email : new String[] {
				"user@hotmail.com",
				"user@yahoo.com",
				"user@gmail.com.otro.com"
		}) {
			mockMvc.perform(post("/v1/auth/register")
							.contentType(APPLICATION_JSON)
							.content("""
									{"fullName":"Gmail Policy Test","email":"%s","password":"StrongPass123!"}
									""".formatted(email)))
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.message").value(
							"Solo se permiten cuentas de correo Gmail (@gmail.com)"));
		}
	}

	@Test
	void publicRegistrationEndpointNormalizesGmailAddressBeforeSavingAndVerification() throws Exception {
		String email = "  MixedCase" + System.nanoTime() + "@GMAIL.COM  ";

		mockMvc.perform(post("/v1/auth/register")
						.contentType(APPLICATION_JSON)
						.content("""
								{"fullName":"Gmail Normalization","email":"%s","password":"StrongPass123!"}
								""".formatted(email)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.email").value(email.trim().toLowerCase()));

		verify(mailService).sendVerificationEmail(
				eq(email.trim().toLowerCase()),
				eq("Gmail Normalization"),
				eq("/auth/verify-email"),
				org.mockito.ArgumentMatchers.anyString());
	}
}
