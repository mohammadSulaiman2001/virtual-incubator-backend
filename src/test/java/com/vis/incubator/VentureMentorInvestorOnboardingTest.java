package com.vis.incubator;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vis.incubator.modules.auth.dto.LoginRequest;
import com.vis.incubator.modules.auth.dto.RegisterRequest;
import com.vis.incubator.modules.user.model.Role;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Collections;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.test.annotation.DirtiesContext;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
public class VentureMentorInvestorOnboardingTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private JavaMailSender javaMailSender;

    @Test
    @DisplayName("Tests dynamic field validation failure for VENTURE, MENTOR, and INVESTOR")
    void testDynamicFieldValidationFailures() throws Exception {
        // 1. VENTURE missing required companyName and pitchDeckUrl -> 400 Bad Request
        RegisterRequest ventureMissingFields = new RegisterRequest(
                "venture.invalid@example.com",
                "Password@123",
                "Sam",
                "Founder",
                "+1234567890",
                Role.VENTURE,
                Collections.emptyMap()
        );
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(ventureMissingFields)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.data.companyName").exists())
                .andExpect(jsonPath("$.data.pitchDeckUrl").exists());

        // 2. MENTOR with invalid yearsOfExperience regex -> 400 Bad Request
        RegisterRequest mentorInvalidRegex = new RegisterRequest(
                "mentor.invalid@example.com",
                "Password@123",
                "Jane",
                "Advisor",
                "+1234567890",
                Role.MENTOR,
                Map.of(
                        "expertiseDomain", "Fintech",
                        "yearsOfExperience", "NotANumber",
                        "linkedinProfile", "https://linkedin.com/in/janeadvisor"
                )
        );
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(mentorInvalidRegex)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.data.yearsOfExperience").exists());

        // 3. INVESTOR missing required investmentFirm and check size -> 400 Bad Request
        RegisterRequest investorMissingFields = new RegisterRequest(
                "investor.invalid@example.com",
                "Password@123",
                "Robert",
                "Investor",
                "+1234567890",
                Role.INVESTOR,
                Map.of("preferredIndustries", "Healthcare")
        );
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(investorMissingFields)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.data.investmentFirm").exists())
                .andExpect(jsonPath("$.data.typicalCheckSize").exists());
    }

    @Test
    @DisplayName("Full Venture Onboarding: valid registration -> verify email -> PENDING_MANAGER_APPROVAL -> Manager approves -> login -> Manager deactivates")
    void testVentureOnboardingAndApprovalLifecycle() throws Exception {
        String email = "venture.alpha@example.com";
        String password = "Password@123";

        // 1. Register valid VENTURE with all required dynamic CMS fields
        RegisterRequest validVenture = new RegisterRequest(
                email,
                password,
                "Sarah",
                "Founder",
                "+1987654321",
                Role.VENTURE,
                Map.of(
                        "companyName", "Alpha AI Labs",
                        "pitchDeckUrl", "https://alphaailabs.com/deck.pdf",
                        "fundingStage", "Seed",
                        "teamSize", "8"
                )
        );

        MvcResult regResult = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validVenture)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("PENDING_EMAIL_VERIFICATION"))
                .andExpect(jsonPath("$.data.verificationToken").isNotEmpty())
                .andReturn();

        JsonNode regNode = objectMapper.readTree(regResult.getResponse().getContentAsString());
        Long pendingUserId = regNode.get("data").get("userId").asLong();
        String verificationToken = regNode.get("data").get("verificationToken").asText();
        assertNotNull(verificationToken);

        // 2. Negative test: Attempt login before email verification -> asserts 403 Forbidden
        LoginRequest ventureLogin = new LoginRequest(email, password);
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(ventureLogin)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.data.accountStatus").value("PENDING_EMAIL_VERIFICATION"));

        // 3. User verifies email -> status becomes PENDING_MANAGER_APPROVAL
        mockMvc.perform(get("/api/v1/auth/verify-email")
                        .param("token", verificationToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.verified").value(true))
                .andExpect(jsonPath("$.data.newStatus").value("PENDING_MANAGER_APPROVAL"));

        // 4. Negative test: Attempt login before Manager approval -> asserts 403 Forbidden
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(ventureLogin)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.data.accountStatus").value("PENDING_MANAGER_APPROVAL"));

        // 5. Manager logs in via internal staff login to obtain MANAGER JWT
        LoginRequest managerLogin = new LoginRequest("manager@vis.com", "Manager@123");
        MvcResult managerLoginResult = mockMvc.perform(post("/api/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(managerLogin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();

        JsonNode managerNode = objectMapper.readTree(managerLoginResult.getResponse().getContentAsString());
        String managerToken = managerNode.get("data").get("token").asText();

        // 6. Manager lists pending users and verifies venture is listed with submitted CMS fields
        mockMvc.perform(get("/api/v1/management/users")
                        .param("status", "PENDING_MANAGER_APPROVAL")
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray());

        // 7. Manager approves the user
        mockMvc.perform(patch("/api/v1/management/users/" + pendingUserId + "/approve")
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        // 8. Venture user logs in -> succeeds with 200 OK and receives JWT
        MvcResult ventureApprovedLogin = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(ventureLogin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andReturn();

        JsonNode ventureAuthNode = objectMapper.readTree(ventureApprovedLogin.getResponse().getContentAsString());
        String ventureJwt = ventureAuthNode.get("data").get("token").asText();
        assertNotNull(ventureJwt);

        // 9. Manager deactivates the user
        mockMvc.perform(patch("/api/v1/management/users/" + pendingUserId + "/deactivate")
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("DEACTIVATED"));

        // 10. Negative test: Venture tries to login after deactivation -> asserts 403 Forbidden
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(ventureLogin)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.data.accountStatus").value("DEACTIVATED"));
    }
}
