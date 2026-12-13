package com.vis.incubator;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vis.incubator.common.security.JwtService;
import com.vis.incubator.modules.auth.dto.LoginRequest;
import com.vis.incubator.modules.auth.dto.RegisterRequest;
import com.vis.incubator.modules.staff.model.StaffRole;
import com.vis.incubator.modules.staff.model.StaffStatus;
import com.vis.incubator.modules.staff.model.StaffUser;
import com.vis.incubator.modules.staff.repository.StaffUserRepository;
import com.vis.incubator.modules.user.model.AccountStatus;
import com.vis.incubator.modules.user.model.Role;
import com.vis.incubator.modules.user.model.User;
import com.vis.incubator.modules.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
public class StaffVsEcosystemAuthSeparationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StaffUserRepository staffUserRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @MockBean
    private JavaMailSender javaMailSender;

    @Test
    @DisplayName("1. Internal Staff Login (POST /api/admin/auth/login) authenticates ADMIN and MANAGER strictly against staff_users")
    void testInternalStaffLoginSuccess() throws Exception {
        // Test Admin login via /api/admin/auth/login
        LoginRequest adminLogin = new LoginRequest("admin@vis.com", "Admin@123");
        MvcResult adminResult = mockMvc.perform(post("/api/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(adminLogin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.role").value("ADMIN"))
                .andReturn();

        String adminToken = objectMapper.readTree(adminResult.getResponse().getContentAsString())
                .path("data").path("token").asText();
        assertEquals("STAFF", jwtService.extractClaim(adminToken, claims -> claims.get("realm", String.class)));

        // Test Manager login via /api/admin/auth/login
        LoginRequest managerLogin = new LoginRequest("manager@vis.com", "Manager@123");
        MvcResult managerResult = mockMvc.perform(post("/api/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(managerLogin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.role").value("MANAGER"))
                .andReturn();

        String managerToken = objectMapper.readTree(managerResult.getResponse().getContentAsString())
                .path("data").path("token").asText();
        assertEquals("STAFF", jwtService.extractClaim(managerToken, claims -> claims.get("realm", String.class)));
    }

    @Test
    @DisplayName("2. Ecosystem user attempting to log in at /api/admin/auth/login is rejected with 401 Unauthorized")
    void testEcosystemUserRejectedAtStaffLogin() throws Exception {
        // Create active ecosystem venture user in users table
        User venture = new User(
                "venture.founder@vis.com",
                passwordEncoder.encode("Password@123"),
                "Tariq",
                "Founder",
                "+966500000099",
                Role.VENTURE,
                AccountStatus.ACTIVE
        );
        venture.setEmailVerified(true);
        userRepository.save(venture);

        // Attempt login at internal staff portal
        LoginRequest loginRequest = new LoginRequest("venture.founder@vis.com", "Password@123");
        mockMvc.perform(post("/api/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("3. Internal staff member attempting to log in at public /api/auth/login is rejected (403 Forbidden)")
    void testStaffUserRejectedAtPublicEcosystemLogin() throws Exception {
        LoginRequest adminLogin = new LoginRequest("admin@vis.com", "Admin@123");
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(adminLogin)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Staff accounts (ADMIN/MANAGER) must log in via the staff portal at /api/admin/auth/login."));

        LoginRequest managerLogin = new LoginRequest("manager@vis.com", "Manager@123");
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(managerLogin)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("4. Ecosystem Registration -> status PENDING_EMAIL_VERIFICATION -> unverified login rejected -> POST verify-email -> ACTIVE")
    void testEcosystemRegistrationAndVerificationFlow() throws Exception {
        RegisterRequest registerRequest = new RegisterRequest(
                "learner.student@vis.com",
                "Password@123",
                "Layla",
                "Al-Mansoor",
                "+966512345678",
                Role.LEARNER,
                Map.of(
                        "educationLevel", "Bachelor's Degree",
                        "areaOfInterest", "Computer Science"
                )
        );

        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("PENDING_EMAIL_VERIFICATION"))
                .andExpect(jsonPath("$.data.verificationToken").isNotEmpty())
                .andReturn();

        String token = objectMapper.readTree(regResult.getResponse().getContentAsString())
                .path("data").path("verificationToken").asText();

        // Check database state
        User user = userRepository.findByEmail("learner.student@vis.com").orElseThrow();
        assertFalse(user.isEmailVerified());
        assertFalse(user.isWhatsappVerified());
        assertFalse(user.isAccountVerified());

        // Attempt login before verification -> 403 Forbidden
        LoginRequest loginRequest = new LoginRequest("learner.student@vis.com", "Password@123");
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.data.accountStatus").value("PENDING_EMAIL_VERIFICATION"));

        // Verify email via POST /api/auth/verify-email
        mockMvc.perform(post("/api/auth/verify-email")
                        .param("token", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.verified").value(true))
                .andExpect(jsonPath("$.data.newStatus").value("ACTIVE"));

        // Login after verification succeeds with 200 OK and realm: ECOSYSTEM
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andReturn();

        String jwtToken = objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .path("data").path("token").asText();
        assertEquals("ECOSYSTEM", jwtService.extractClaim(jwtToken, claims -> claims.get("realm", String.class)));
    }

    @Test
    @DisplayName("5. Either/Or Verification Rule: User with whatsapp_verified=1 and email_verified=0 is considered verified")
    void testWhatsAppOnlyVerificationActivatesUser() throws Exception {
        // Emulate DB record with email_verified=0, whatsapp_verified=1 (like user id=15 in DB)
        User learner = new User(
                "whatsapp.verified@vis.com",
                passwordEncoder.encode("Password@123"),
                "Reem",
                "Al-Ghamdi",
                "+966598765432",
                Role.LEARNER,
                AccountStatus.ACTIVE
        );
        learner.setEmailVerified(false);
        learner.setWhatsappVerified(true);
        userRepository.save(learner);

        assertTrue(learner.isAccountVerified(), "isAccountVerified() must be true when whatsappVerified is true");

        // Login succeeds because account is verified via WhatsApp
        LoginRequest loginRequest = new LoginRequest("whatsapp.verified@vis.com", "Password@123");
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));
    }

    @Test
    @DisplayName("6. Venture Employee Linking: EMPLOYEE in users table with employer_venture_id and job_title logs in successfully")
    void testVentureEmployeeRelationshipAndLogin() throws Exception {
        // Create active Venture founder
        User venture = new User(
                "venture.corp@vis.com",
                passwordEncoder.encode("Password@123"),
                "Khalid",
                "Founder",
                "+966500112233",
                Role.VENTURE,
                AccountStatus.ACTIVE
        );
        venture.setEmailVerified(true);
        User savedVenture = userRepository.save(venture);

        // Register EMPLOYEE directly linked to employer venture
        RegisterRequest employeeReg = new RegisterRequest(
                "candidate.engineer@vis.com",
                "Password@123",
                "Sami",
                "Developer",
                "+966555443322",
                Role.EMPLOYEE,
                Map.of(),
                savedVenture.getId(),
                "Lead AI Engineer"
        );

        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(employeeReg)))
                .andExpect(status().isCreated())
                .andReturn();

        String token = objectMapper.readTree(regResult.getResponse().getContentAsString())
                .path("data").path("verificationToken").asText();

        // Verify email
        mockMvc.perform(post("/api/auth/verify-email").param("token", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.newStatus").value("ACTIVE"));

        // Check database entity relationship
        User savedEmployee = userRepository.findByEmail("candidate.engineer@vis.com").orElseThrow();
        assertEquals(Role.EMPLOYEE, savedEmployee.getRole());
        assertEquals("Lead AI Engineer", savedEmployee.getJobTitle());
        assertNotNull(savedEmployee.getEmployerVenture());
        assertEquals(savedVenture.getId(), savedEmployee.getEmployerVenture().getId());

        // Login as EMPLOYEE succeeds via public /api/auth/login
        LoginRequest loginRequest = new LoginRequest("candidate.engineer@vis.com", "Password@123");
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("EMPLOYEE"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andReturn();

        String jwtToken = objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .path("data").path("token").asText();
        assertEquals("ECOSYSTEM", jwtService.extractClaim(jwtToken, claims -> claims.get("realm", String.class)));
        Number employerIdClaim = jwtService.extractClaim(jwtToken, claims -> claims.get("employerVentureId", Number.class));
        assertNotNull(employerIdClaim);
        assertEquals(savedVenture.getId().longValue(), employerIdClaim.longValue());
    }

    @Test
    @DisplayName("7. Staff JWT Filter Route: Manager token accesses /api/manager/approvals; Ecosystem token rejected")
    void testStaffAuthorizationAndFilterRouting() throws Exception {
        // Manager logs in via /api/admin/auth/login
        LoginRequest managerLogin = new LoginRequest("manager@vis.com", "Manager@123");
        MvcResult managerLoginResult = mockMvc.perform(post("/api/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(managerLogin)))
                .andExpect(status().isOk())
                .andReturn();

        String managerJwt = objectMapper.readTree(managerLoginResult.getResponse().getContentAsString())
                .path("data").path("token").asText();

        // Manager accesses manager approvals endpoint -> 200 OK
        mockMvc.perform(get("/api/manager/approvals")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        // Create active ecosystem learner
        User learner = new User(
                "learner.student2@vis.com",
                passwordEncoder.encode("Password@123"),
                "Mona",
                "Ali",
                "+966555111222",
                Role.LEARNER,
                AccountStatus.ACTIVE
        );
        learner.setEmailVerified(true);
        userRepository.save(learner);

        LoginRequest learnerLogin = new LoginRequest("learner.student2@vis.com", "Password@123");
        MvcResult learnerLoginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(learnerLogin)))
                .andExpect(status().isOk())
                .andReturn();

        String learnerJwt = objectMapper.readTree(learnerLoginResult.getResponse().getContentAsString())
                .path("data").path("token").asText();

        // Ecosystem user attempts to access manager approvals endpoint -> 403 Forbidden
        mockMvc.perform(get("/api/manager/approvals")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + learnerJwt))
                .andExpect(status().isForbidden());
    }
}
