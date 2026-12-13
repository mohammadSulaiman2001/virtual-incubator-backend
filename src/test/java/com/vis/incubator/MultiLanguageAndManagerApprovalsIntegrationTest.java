package com.vis.incubator;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vis.incubator.modules.auth.dto.LoginRequest;
import com.vis.incubator.modules.auth.dto.RegisterRequest;
import com.vis.incubator.modules.user.model.Role;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
public class MultiLanguageAndManagerApprovalsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private JavaMailSender javaMailSender;

    @Test
    @DisplayName("Module 1: Signup with Accept-Language 'ar' uses Arabic template with placeholders replaced")
    void testArabicEmailTemplateSignupAndVerify() throws Exception {
        RegisterRequest registerRequest = new RegisterRequest(
                "ahmed.arabic@example.com",
                "Password@123",
                "أحمد",
                "المؤسس",
                "+966500000001",
                Role.PRACTITIONER,
                Map.of(
                        "educationLevel", "Bachelor's Degree",
                        "areaOfInterest", "Artificial Intelligence"
                )
        );

        MvcResult signupResult = mockMvc.perform(post("/api/auth/signup")
                        .header("Accept-Language", "ar,en;q=0.9")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.verificationToken").isNotEmpty())
                .andReturn();

        JsonNode jsonNode = objectMapper.readTree(signupResult.getResponse().getContentAsString());
        String token = jsonNode.get("data").get("verificationToken").asText();

        // Verify Arabic email message was constructed and dispatched
        ArgumentCaptor<SimpleMailMessage> messageCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(javaMailSender, atLeastOnce()).send(messageCaptor.capture());
        SimpleMailMessage sentMessage = messageCaptor.getValue();

        assertNotNull(sentMessage);
        assertEquals("ahmed.arabic@example.com", sentMessage.getTo()[0]);
        assertTrue(sentMessage.getSubject().contains("تأكيد بريدك الإلكتروني"), "Subject should be in Arabic");
        assertTrue(sentMessage.getText().contains("أحمد"), "Placeholders {{name}} should be replaced with user name");
        assertTrue(sentMessage.getText().contains("token=" + token), "Placeholders {{verification_link}} should be replaced");

        // Test Verification Endpoint: GET /api/auth/verify?token=...
        mockMvc.perform(get("/api/auth/verify")
                        .param("token", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.verified").value(true))
                .andExpect(jsonPath("$.data.newStatus").value("ACTIVE"));
    }

    @Test
    @DisplayName("Module 1: Signup with Accept-Language 'en' uses English template with placeholders")
    void testEnglishEmailTemplateSignup() throws Exception {
        RegisterRequest registerRequest = new RegisterRequest(
                "john.english@example.com",
                "Password@123",
                "John",
                "Smith",
                "+1234567890",
                Role.PRACTITIONER,
                Map.of(
                        "educationLevel", "Master's Degree",
                        "areaOfInterest", "FinTech"
                )
        );

        mockMvc.perform(post("/api/auth/signup")
                        .header("Accept-Language", "en-US,en;q=0.9")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true));

        ArgumentCaptor<SimpleMailMessage> messageCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(javaMailSender, atLeastOnce()).send(messageCaptor.capture());
        SimpleMailMessage sentMessage = messageCaptor.getValue();

        assertNotNull(sentMessage);
        assertTrue(sentMessage.getSubject().contains("Verify Your Email"), "Subject should be in English");
        assertTrue(sentMessage.getText().contains("John"), "Placeholders {{name}} should be replaced with John");
        assertTrue(sentMessage.getText().contains("token="), "Placeholders {{verification_link}} should be replaced");
    }

    @Test
    @DisplayName("Module 2: Manager Approvals Advanced Filtering with JPA Specifications (role, status, keyword, pagination)")
    void testManagerApprovalsAdvancedFiltering() throws Exception {
        // 1. Manager logs in via internal staff login
        LoginRequest managerLogin = new LoginRequest("manager@vis.com", "Manager@123");
        MvcResult managerLoginResult = mockMvc.perform(post("/api/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(managerLogin)))
                .andExpect(status().isOk())
                .andReturn();

        String managerToken = objectMapper.readTree(managerLoginResult.getResponse().getContentAsString())
                .get("data").get("token").asText();

        // 2. Register Venture 1 (Sarah Founder, company Alpha Tech)
        RegisterRequest v1 = new RegisterRequest(
                "sarah.venture@example.com",
                "Password@123",
                "Sarah",
                "Founder",
                "+1111111111",
                Role.VENTURE,
                Map.of(
                        "companyName", "Alpha Tech",
                        "pitchDeckUrl", "https://alphatech.com/deck.pdf",
                        "fundingStage", "Seed"
                )
        );
        MvcResult v1Result = mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(v1)))
                .andExpect(status().isCreated())
                .andReturn();
        String v1Token = objectMapper.readTree(v1Result.getResponse().getContentAsString())
                .get("data").get("verificationToken").asText();
        // Verify email so status becomes PENDING_MANAGER_APPROVAL
        mockMvc.perform(get("/api/auth/verify").param("token", v1Token)).andExpect(status().isOk());

        // 3. Register Mentor 1 (Dr. Robert Advisor)
        RegisterRequest m1 = new RegisterRequest(
                "robert.mentor@example.com",
                "Password@123",
                "Robert",
                "Advisor",
                "+2222222222",
                Role.MENTOR,
                Map.of(
                        "expertiseDomain", "Cloud Architecture",
                        "yearsOfExperience", "15",
                        "linkedinProfile", "https://linkedin.com/in/robertadvisor"
                )
        );
        MvcResult m1Result = mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(m1)))
                .andExpect(status().isCreated())
                .andReturn();
        String m1Token = objectMapper.readTree(m1Result.getResponse().getContentAsString())
                .get("data").get("verificationToken").asText();
        mockMvc.perform(get("/api/auth/verify").param("token", m1Token)).andExpect(status().isOk());

        // 4. Test Filtering by role=VENTURE
        mockMvc.perform(get("/api/manager/approvals")
                        .param("role", "VENTURE")
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content").isArray())
                .andExpect(jsonPath("$.data.content[0].role").value("VENTURE"))
                .andExpect(jsonPath("$.data.content[0].email").value("sarah.venture@example.com"));

        // 5. Test Filtering by role=MENTOR
        mockMvc.perform(get("/api/manager/approvals")
                        .param("role", "MENTOR")
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].role").value("MENTOR"))
                .andExpect(jsonPath("$.data.content[0].email").value("robert.mentor@example.com"));

        // 6. Test Filtering by status=PENDING
        mockMvc.perform(get("/api/manager/approvals")
                        .param("status", "PENDING")
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalElements").value(2));

        // 7. Test Filtering by keyword="Sarah"
        mockMvc.perform(get("/api/manager/approvals")
                        .param("keyword", "Sarah")
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].firstName").value("Sarah"));

        // 8. Test Filtering by keyword in email "robert.mentor"
        mockMvc.perform(get("/api/manager/approvals")
                        .param("keyword", "robert.mentor")
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].email").value("robert.mentor@example.com"));

        // 9. Test Pagination and Sorting
        mockMvc.perform(get("/api/manager/approvals")
                        .param("page", "0")
                        .param("size", "1")
                        .param("sort", "id,asc")
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.size").value(1))
                .andExpect(jsonPath("$.data.number").value(0))
                .andExpect(jsonPath("$.data.content.length()").value(1));
    }
}
