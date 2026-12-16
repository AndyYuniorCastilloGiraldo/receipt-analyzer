package com.receiptanalyzer;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
		"app.security.require-https=true",
		"server.forward-headers-strategy=framework"
})
@AutoConfigureMockMvc
class HttpsSecurityIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void rejectsInsecureApiRequestsAndLeavesInternalHealthCheckAvailable() throws Exception {
		mockMvc.perform(get("/v1/users/me"))
				.andExpect(status().isBadRequest());

		mockMvc.perform(get("/health"))
				.andExpect(status().isOk());

		mockMvc.perform(get("/v1/users/me").header("X-Forwarded-Proto", "https"))
				.andExpect(status().isUnauthorized());
	}
}
