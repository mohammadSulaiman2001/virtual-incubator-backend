package com.vis.incubator;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vis.incubator.modules.auth.dto.LoginRequest;
import com.vis.incubator.modules.auth.dto.RegisterRequest;
import com.vis.incubator.modules.user.model.AccountStatus;
import com.vis.incubator.modules.user.model.Role;
import com.vis.incubator.modules.user.model.User;
import com.vis.incubator.modules.user.repository.UserRepository;
import com.vis.incubator.modules.venture.dto.AcceptInvitationRequest;
import com.vis.incubator.modules.venture.dto.InviteEmployeeRequest;
import com.vis.incubator.modules.venture.model.VentureEmployeeInvitation;
import com.vis.incubator.modules.venture.repository.VentureEmployeeInvitationRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VentureEmployeeIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VentureEmployeeInvitationRepository invitationRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    @DisplayName("1. Public signup is forbidden for EMPLOYEE role")
    void testPublicSignupForbiddenForEmployee() throws Exception {
        RegisterRequest publicRequest = new RegisterRequest(
                "unauthorized.employee." + UUID.randomUUID() + "@vis.com",
                "Password@123",
                "Self",
                "Registered",
                "+966500000001",
                Role.EMPLOYEE,
                Map.of()
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(publicRequest)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("2. Full Venture Employee Invitation and Onboarding Lifecycle")
    void testVentureEmployeeInvitationLifecycle() throws Exception {
        // Step 1: Create and login as an ACTIVE Venture Founder
        String ventureEmail = "founder." + UUID.randomUUID() + "@vis.com";
        User venture = new User(
                ventureEmail,
                passwordEncoder.encode("Founder@123"),
                "Kareem",
                "Founder",
                "+966501112233",
                Role.VENTURE,
                AccountStatus.ACTIVE
        );
        venture.setEmailVerified(true);
        userRepository.save(venture);

        LoginRequest ventureLogin = new LoginRequest(ventureEmail, "Founder@123");
        MvcResult ventureLoginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(ventureLogin)))
                .andExpect(status().isOk())
                .andReturn();

        String ventureToken = objectMapper.readTree(ventureLoginResult.getResponse().getContentAsString())
                .path("data").path("token").asText();

        // Step 2: Venture sends an invitation to an employee
        String employeeEmail = "candidate." + UUID.randomUUID() + "@vis.com";
        InviteEmployeeRequest inviteRequest = new InviteEmployeeRequest(employeeEmail, "Lead Backend Engineer");

        MvcResult inviteResult = mockMvc.perform(post("/api/venture/employees/invite")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ventureToken)
                        .header("Accept-Language", "en")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(inviteRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.email").value(employeeEmail))
                .andExpect(jsonPath("$.data.jobTitle").value("Lead Backend Engineer"))
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.data.invitationToken").isNotEmpty())
                .andReturn();

        String invitationToken = objectMapper.readTree(inviteResult.getResponse().getContentAsString())
                .path("data").path("invitationToken").asText();

        // Step 3: Duplicate invite attempt is rejected with 409 Conflict
        mockMvc.perform(post("/api/venture/employees/invite")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ventureToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(inviteRequest)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false));

        // Step 4: Prospective employee validates token
        mockMvc.perform(get("/api/auth/invitation/validate")
                        .param("token", invitationToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.email").value(employeeEmail))
                .andExpect(jsonPath("$.data.jobTitle").value("Lead Backend Engineer"))
                .andExpect(jsonPath("$.data.ventureName").value("Kareem Founder"))
                .andExpect(jsonPath("$.data.valid").value(true));

        // Step 5: Employee accepts invitation and registers
        AcceptInvitationRequest acceptRequest = new AcceptInvitationRequest(
                invitationToken,
                "Sara",
                "Engineer",
                "+966504445566",
                "Employee@123"
        );

        MvcResult acceptResult = mockMvc.perform(post("/api/auth/invitation/accept")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(acceptRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.email").value(employeeEmail))
                .andExpect(jsonPath("$.data.role").value("EMPLOYEE"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andReturn();

        String employeeJwt = objectMapper.readTree(acceptResult.getResponse().getContentAsString())
                .path("data").path("token").asText();

        // Step 6: Verify employee record in DB
        User employee = userRepository.findByEmail(employeeEmail).orElseThrow();
        assertEquals(Role.EMPLOYEE, employee.getRole());
        assertEquals(AccountStatus.ACTIVE, employee.getStatus());
        assertTrue(employee.isEmailVerified());
        assertNotNull(employee.getEmployerVenture());
        assertEquals(venture.getId(), employee.getEmployerVenture().getId());
        assertEquals("Lead Backend Engineer", employee.getJobTitle());

        // Step 7: Employee can log in via standard /api/auth/login
        LoginRequest empLogin = new LoginRequest(employeeEmail, "Employee@123");
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(empLogin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.role").value("EMPLOYEE"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        // Step 8: Employee profile endpoint shows jobTitle and employerVentureName
        mockMvc.perform(get("/api/user/profile")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + employeeJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.role").value("EMPLOYEE"))
                .andExpect(jsonPath("$.data.jobTitle").value("Lead Backend Engineer"))
                .andExpect(jsonPath("$.data.employerVentureName").value("Kareem Founder"));

        // Step 9: Venture lists team members
        mockMvc.perform(get("/api/venture/employees")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ventureToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[?(@.email == '" + employeeEmail + "')].jobTitle").value("Lead Backend Engineer"));

        // Step 10: Attempting to accept the same token again fails
        mockMvc.perform(post("/api/auth/invitation/accept")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(acceptRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("3. Venture revokes pending invitation")
    void testRevokeInvitation() throws Exception {
        String ventureEmail = "founder2." + UUID.randomUUID() + "@vis.com";
        User venture = new User(
                ventureEmail,
                passwordEncoder.encode("Founder@123"),
                "Laila",
                "CEO",
                "+966502223344",
                Role.VENTURE,
                AccountStatus.ACTIVE
        );
        venture.setEmailVerified(true);
        userRepository.save(venture);

        LoginRequest ventureLogin = new LoginRequest(ventureEmail, "Founder@123");
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(ventureLogin)))
                .andExpect(status().isOk())
                .andReturn();

        String ventureToken = objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .path("data").path("token").asText();

        // Invite employee
        String employeeEmail = "candidate2." + UUID.randomUUID() + "@vis.com";
        InviteEmployeeRequest inviteRequest = new InviteEmployeeRequest(employeeEmail, "UI Designer");

        MvcResult inviteResult = mockMvc.perform(post("/api/venture/employees/invite")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ventureToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(inviteRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        Long inviteId = objectMapper.readTree(inviteResult.getResponse().getContentAsString())
                .path("data").path("id").asLong();
        String token = objectMapper.readTree(inviteResult.getResponse().getContentAsString())
                .path("data").path("invitationToken").asText();

        // Revoke the invitation
        mockMvc.perform(delete("/api/venture/employees/invitations/" + inviteId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ventureToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        // Validate revoked token -> 400 Bad Request
        mockMvc.perform(get("/api/auth/invitation/validate")
                        .param("token", token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }
}

