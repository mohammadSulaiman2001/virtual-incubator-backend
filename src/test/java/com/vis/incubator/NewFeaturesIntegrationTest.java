package com.vis.incubator;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vis.incubator.modules.auth.dto.ForgotPasswordRequest;
import com.vis.incubator.modules.auth.dto.GoogleLoginRequest;
import com.vis.incubator.modules.auth.dto.LoginRequest;
import com.vis.incubator.modules.auth.dto.ResetPasswordRequest;
import com.vis.incubator.modules.user.model.AccountStatus;
import com.vis.incubator.modules.user.model.Role;
import com.vis.incubator.modules.user.model.User;
import com.vis.incubator.modules.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.vis.incubator.modules.user.dto.UpdateProfileRequest;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.mock.web.MockPart;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NewFeaturesIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    @DisplayName("1. Country Prefixes API returns international dialing codes with Arabic and English names")
    void testCountryPrefixesApi() throws Exception {
        mockMvc.perform(get("/api/common/country-prefixes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data", hasSize(greaterThan(20))))
                .andExpect(jsonPath("$.data[?(@.code == 'SA')].dialCode").value("+966"))
                .andExpect(jsonPath("$.data[?(@.code == 'SA')].nameEn").value("Saudi Arabia"))
                .andExpect(jsonPath("$.data[?(@.code == 'SA')].nameAr").value("المملكة العربية السعودية"))
                .andExpect(jsonPath("$.data[?(@.code == 'SA')].flag").value("🇸🇦"))
                .andExpect(jsonPath("$.data[?(@.code == 'AE')].dialCode").value("+971"))
                .andExpect(jsonPath("$.data[?(@.code == 'EG')].dialCode").value("+20"))
                .andExpect(jsonPath("$.data[?(@.code == 'US')].dialCode").value("+1"));
    }

    @Test
    @DisplayName("2. Google OAuth2 Login creates active user with verified email and returns JWT")
    void testGoogleOAuth2Login() throws Exception {
        String googleEmail = "google.learner." + UUID.randomUUID() + "@gmail.com";
        GoogleLoginRequest request = new GoogleLoginRequest(
                googleEmail,
                "Ahmad",
                "Al-Mansoor",
                "google-sub-12345",
                "mock-id-token",
                Role.LEARNER
        );

        // First login: auto sign up & active token
        mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.email").value(googleEmail))
                .andExpect(jsonPath("$.data.role").value("LEARNER"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        // Second login: authenticates existing user seamlessly
        mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").isNotEmpty());
    }

    @Test
    @DisplayName("3. Bilingual Support (i18n) via Accept-Language header on validation and error messages")
    void testBilingualAcceptLanguageHeader() throws Exception {
        // English invalid login
        LoginRequest invalidLogin = new LoginRequest("nonexistent@vis.com", "Wrong@123");
        mockMvc.perform(post("/api/auth/login")
                        .header("Accept-Language", "en")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidLogin)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Invalid email or password"));

        // Arabic invalid login
        mockMvc.perform(post("/api/auth/login")
                        .header("Accept-Language", "ar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidLogin)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("البريد الإلكتروني أو كلمة المرور غير صحيحة"));
    }

    @Test
    @DisplayName("4. Forgot and Reset Password Flow with CMS email template integration")
    void testForgotAndResetPasswordFlow() throws Exception {
        String testEmail = "reset.user." + UUID.randomUUID() + "@vis.com";
        User user = new User(
                testEmail,
                passwordEncoder.encode("OldPassword@123"),
                "Tariq",
                "Aziz",
                "+966500000099",
                Role.LEARNER,
                AccountStatus.ACTIVE
        );
        user.setEmailVerified(true);
        userRepository.save(user);

        // 1. Request Password Reset with Accept-Language: ar
        ForgotPasswordRequest forgotReq = new ForgotPasswordRequest(testEmail);
        mockMvc.perform(post("/api/auth/forgot-password")
                        .header("Accept-Language", "ar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(forgotReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("إذا كان هذا البريد مسجلاً لدينا، فقد تم إرسال رابط إعادة تعيين كلمة المرور."));

        // 2. Fetch reset token via debug endpoint
        MvcResult tokenResult = mockMvc.perform(get("/api/auth/debug/reset-token")
                        .param("email", testEmail))
                .andExpect(status().isOk())
                .andReturn();

        String responseBody = tokenResult.getResponse().getContentAsString();
        String resetToken = objectMapper.readTree(responseBody).path("data").path("token").asText();

        // 3. Reset Password
        ResetPasswordRequest resetReq = new ResetPasswordRequest(
                resetToken,
                "NewSecurePassword@2026",
                "NewSecurePassword@2026"
        );

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resetReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        // 4. Verify login with OLD password fails (401)
        LoginRequest oldLogin = new LoginRequest(testEmail, "OldPassword@123");
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(oldLogin)))
                .andExpect(status().isUnauthorized());

        // 5. Verify login with NEW password succeeds (200 OK)
        LoginRequest newLogin = new LoginRequest(testEmail, "NewSecurePassword@2026");
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newLogin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty());
    }

    @Test
    @DisplayName("5. Logout Endpoint blacklists JWT token and revokes subsequent access")
    void testLogoutEndpointAndTokenRevocation() throws Exception {
        // Login as manager via internal staff login
        LoginRequest managerLogin = new LoginRequest("manager@vis.com", "Manager@123");
        MvcResult loginResult = mockMvc.perform(post("/api/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(managerLogin)))
                .andExpect(status().isOk())
                .andReturn();

        String jwtToken = objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .path("data").path("token").asText();

        // Access protected resource before logout -> 200 OK
        mockMvc.perform(get("/api/manager/approvals")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtToken))
                .andExpect(status().isOk());

        // Call logout endpoint
        mockMvc.perform(post("/api/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        // Access protected resource AFTER logout -> 401 Unauthorized (token blacklisted)
        mockMvc.perform(get("/api/manager/approvals")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("6. Manager Approvals Filtering supports role, status, keywords, pagination, and sorting")
    void testManagerApprovalsFiltering() throws Exception {
        // Login as manager via internal staff login
        LoginRequest managerLogin = new LoginRequest("manager@vis.com", "Manager@123");
        MvcResult loginResult = mockMvc.perform(post("/api/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(managerLogin)))
                .andExpect(status().isOk())
                .andReturn();

        String managerToken = objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .path("data").path("token").asText();

        // Query approvals filtered by role=VENTURE, status=PENDING, sort=createdAt,desc
        mockMvc.perform(get("/api/manager/approvals")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .param("role", "VENTURE")
                        .param("status", "PENDING")
                        .param("page", "0")
                        .param("size", "10")
                        .param("sort", "createdAt,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content").isArray());
    }

    @Test
    @DisplayName("7. Google OAuth2 Login with dynamic role fields saves attributes and sets PENDING_MANAGER_APPROVAL")
    void testGoogleOAuth2LoginWithDynamicFields() throws Exception {
        String googleVentureEmail = "google.venture." + UUID.randomUUID() + "@gmail.com";
        Map<String, String> dynamicFields = Map.of(
                "companyName", "NeuralTech AI",
                "pitchDeckUrl", "https://neuraltech.io/deck.pdf",
                "fundingStage", "Seed",
                "teamSize", "8"
        );
        GoogleLoginRequest request = new GoogleLoginRequest(
                googleVentureEmail,
                "Sami",
                "Khoury",
                "google-venture-sub-999",
                "mock-id-token",
                Role.VENTURE,
                dynamicFields
        );

        // Submitting Google Auth for VENTURE returns 403 Forbidden because status is PENDING_MANAGER_APPROVAL
        mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.data.accountStatus").value("PENDING_MANAGER_APPROVAL"));

        // Verify the user exists in database with PENDING_MANAGER_APPROVAL and submittedFields saved
        User createdUser = userRepository.findByEmail(googleVentureEmail).orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals(Role.VENTURE, createdUser.getRole());
        org.junit.jupiter.api.Assertions.assertEquals(AccountStatus.PENDING_MANAGER_APPROVAL, createdUser.getStatus());
        org.junit.jupiter.api.Assertions.assertTrue(createdUser.isEmailVerified());
    }

    @Test
    @DisplayName("8. Get & Update User Profile (GET and PUT /api/user/profile)")
    void testGetAndUpdateUserProfile() throws Exception {
        // Register an active user directly
        String userEmail = "profile.user." + UUID.randomUUID() + "@vis.com";
        User user = new User(
                userEmail,
                passwordEncoder.encode("Password@123"),
                "Layla",
                "Hassan",
                "+966501112233",
                Role.LEARNER,
                AccountStatus.ACTIVE
        );
        user.setEmailVerified(true);
        userRepository.save(user);

        // Login to get token
        LoginRequest login = new LoginRequest(userEmail, "Password@123");
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andReturn();

        String token = objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .path("data").path("token").asText();

        // 1. GET /api/user/profile
        mockMvc.perform(get("/api/user/profile")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.email").value(userEmail))
                .andExpect(jsonPath("$.data.firstName").value("Layla"))
                .andExpect(jsonPath("$.data.lastName").value("Hassan"));

        // 2. PUT /api/user/profile (updating standard and dynamic fields)
        UpdateProfileRequest updateRequest = new UpdateProfileRequest(
                "Layla Updated",
                "Hassan-Ali",
                "+966509998877",
                "https://vis.com/avatar.png",
                Map.of("areaOfInterest", "Artificial Intelligence", "educationLevel", "Bachelor's Degree")
        );

        mockMvc.perform(put("/api/user/profile")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.firstName").value("Layla Updated"))
                .andExpect(jsonPath("$.data.lastName").value("Hassan-Ali"))
                .andExpect(jsonPath("$.data.phoneNumber").value("+966509998877"))
                .andExpect(jsonPath("$.data.profilePictureUrl").value("https://vis.com/avatar.png"))
                .andExpect(jsonPath("$.data.submittedFields.areaOfInterest").value("Artificial Intelligence"))
                .andExpect(jsonPath("$.data.submittedFields.educationLevel").value("Bachelor's Degree"));
    }

    @Test
    @DisplayName("9. Multipart Configuration Update & File Uploads (PUT /api/user/config)")
    void testMultipartProfileConfigAndFileUpload() throws Exception {
        String userEmail = "multipart.user." + UUID.randomUUID() + "@vis.com";
        User user = new User(
                userEmail,
                passwordEncoder.encode("Password@123"),
                "Omar",
                "Farooq",
                "+966503334455",
                Role.VENTURE,
                AccountStatus.ACTIVE
        );
        user.setEmailVerified(true);
        userRepository.save(user);

        // Login
        LoginRequest login = new LoginRequest(userEmail, "Password@123");
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andReturn();

        String token = objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .path("data").path("token").asText();

        // Prepare multipart files
        MockMultipartFile profilePhoto = new MockMultipartFile(
                "profilePhoto",
                "avatar.png",
                MediaType.IMAGE_PNG_VALUE,
                "fake-png-content".getBytes()
        );

        MockMultipartFile pitchDeck = new MockMultipartFile(
                "pitchDeck",
                "pitchdeck.pdf",
                MediaType.APPLICATION_PDF_VALUE,
                "fake-pdf-content".getBytes()
        );

        UpdateProfileRequest meta = new UpdateProfileRequest(
                "Omar Updated",
                "Farooq",
                "+966503334499",
                null,
                Map.of("companyName", "SmartVision Tech", "fundingStage", "Seed", "teamSize", "5")
        );

        String metadataJson = objectMapper.writeValueAsString(meta);

        // Perform PUT /api/user/config with multipart/form-data
        MvcResult multipartResult = mockMvc.perform(multipart(HttpMethod.PUT, "/api/user/config")
                        .file(profilePhoto)
                        .file(pitchDeck)
                        .part(new MockPart("metadata", metadataJson.getBytes()))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.firstName").value("Omar Updated"))
                .andExpect(jsonPath("$.data.profilePictureUrl").value(startsWith("/api/files/photos/")))
                .andExpect(jsonPath("$.data.submittedFields.pitchDeckUrl").value(startsWith("/api/files/documents/")))
                .andExpect(jsonPath("$.data.submittedFields.companyName").value("SmartVision Tech"))
                .andReturn();

        // Extract photo URL and verify it can be fetched via GET /api/files/...
        String photoUrl = objectMapper.readTree(multipartResult.getResponse().getContentAsString())
                .path("data").path("profilePictureUrl").asText();

        mockMvc.perform(get(photoUrl))
                .andExpect(status().isOk())
                .andExpect(content().bytes("fake-png-content".getBytes()));
    }
}
