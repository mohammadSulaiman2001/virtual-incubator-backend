package com.vis.incubator;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vis.incubator.modules.auth.dto.LoginRequest;
import com.vis.incubator.modules.auth.dto.RegisterRequest;
import com.vis.incubator.modules.auth.dto.SendOtpRequest;
import com.vis.incubator.modules.auth.dto.VerifyOtpRequest;
import com.vis.incubator.modules.auth.model.OtpChannel;
import com.vis.incubator.modules.auth.model.OtpPurpose;
import com.vis.incubator.modules.auth.service.OtpService;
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
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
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
public class OtpAndEitherOrVerificationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OtpService otpService;

    @MockBean
    private JavaMailSender javaMailSender;

    @Test
    @DisplayName("Either/Or Rule: Unverified user login is rejected (403) with localized en/ar prompt")
    void testUnverifiedLoginRejectionLocalized() throws Exception {
        String email = "unverified.user@vis.com";
        String password = "Password@123";

        RegisterRequest registerRequest = new RegisterRequest(
                email,
                password,
                "Sara",
                "Founder",
                "+966500000011",
                Role.VENTURE,
                Map.of(
                        "companyName", "Saudi HealthTech",
                        "pitchDeckUrl", "https://example.com/pitch.pdf",
                        "fundingStage", "Seed"
                )
        );

        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true));

        LoginRequest loginRequest = new LoginRequest(email, password);

        // 1. English login check (default)
        mockMvc.perform(post("/api/auth/login")
                        .header("Accept-Language", "en")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Please verify your account via either Email or WhatsApp before logging in."))
                .andExpect(jsonPath("$.data.accountStatus").value("PENDING_EMAIL_VERIFICATION"));

        // 2. Arabic login check
        mockMvc.perform(post("/api/auth/login")
                        .header("Accept-Language", "ar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("يرجى تأكيد حسابك عبر البريد الإلكتروني أو واتساب أولاً قبل تسجيل الدخول."))
                .andExpect(jsonPath("$.data.accountStatus").value("PENDING_EMAIL_VERIFICATION"));
    }

    @Test
    @DisplayName("Email OTP Verification: Send OTP -> verify -> auto-activates user, returns JWT & enables immediate login")
    void testEmailOtpVerificationFlow() throws Exception {
        String email = "email.otp.venture@vis.com";
        String password = "Password@123";

        RegisterRequest registerRequest = new RegisterRequest(
                email,
                password,
                "Fahad",
                "Al-Otaibi",
                "+966501112233",
                Role.VENTURE,
                Map.of(
                        "companyName", "Desert AI",
                        "pitchDeckUrl", "https://example.com/deck.pdf",
                        "fundingStage", "Pre-Seed"
                )
        );

        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated());

        User userBefore = userRepository.findByEmail(email).orElseThrow();
        assertFalse(userBefore.isEmailVerified());
        assertFalse(userBefore.isWhatsappVerified());
        assertFalse(userBefore.isAccountVerified());

        // 1. Request OTP via EMAIL
        SendOtpRequest sendOtpRequest = new SendOtpRequest(email, OtpChannel.EMAIL, OtpPurpose.REGISTRATION);
        mockMvc.perform(post("/api/auth/otp/send")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sendOtpRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.channel").value("EMAIL"))
                .andExpect(jsonPath("$.data.identifier").value(email));

        // 2. Retrieve generated OTP code via debug endpoint
        MvcResult debugResult = mockMvc.perform(get("/api/auth/otp/debug").param("identifier", email))
                .andExpect(status().isOk())
                .andReturn();
        String otpCode = objectMapper.readTree(debugResult.getResponse().getContentAsString())
                .get("data").get("otpCode").asText();
        assertNotNull(otpCode);
        assertEquals(6, otpCode.length());

        // 3. Negative: verify with invalid OTP code
        VerifyOtpRequest invalidRequest = new VerifyOtpRequest(email, "999999", OtpChannel.EMAIL, OtpPurpose.REGISTRATION);
        mockMvc.perform(post("/api/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        // 4. Verify with correct OTP code -> auto-activates user to ACTIVE and returns JWT access token
        VerifyOtpRequest validRequest = new VerifyOtpRequest(email, otpCode, OtpChannel.EMAIL, OtpPurpose.REGISTRATION);
        MvcResult verifyResult = mockMvc.perform(post("/api/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.verified").value(true))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();

        JsonNode verifyNode = objectMapper.readTree(verifyResult.getResponse().getContentAsString());
        String jwtFromOtp = verifyNode.get("data").get("token").asText();
        assertNotNull(jwtFromOtp);

        // 5. Check database state
        User userAfter = userRepository.findByEmail(email).orElseThrow();
        assertTrue(userAfter.isEmailVerified());
        assertFalse(userAfter.isWhatsappVerified());
        assertTrue(userAfter.isAccountVerified());
        assertEquals(AccountStatus.ACTIVE, userAfter.getStatus());

        // 6. User can also log in directly with credentials
        LoginRequest loginRequest = new LoginRequest(email, password);
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.token").isNotEmpty());
    }

    @Test
    @DisplayName("WhatsApp OTP Verification: Send OTP to phone -> verify -> auto-activates user, marks whatsappVerified & returns JWT")
    void testWhatsAppOtpVerificationFlow() throws Exception {
        String email = "whatsapp.mentor@vis.com";
        String phone = "+966555987654";
        String password = "Password@123";

        RegisterRequest registerRequest = new RegisterRequest(
                email,
                password,
                "Dr. Khalid",
                "Al-Harbi",
                phone,
                Role.MENTOR,
                Map.of(
                        "expertiseDomain", "Biotech & Genomics",
                        "yearsOfExperience", "12",
                        "linkedinProfile", "https://linkedin.com/in/khalid"
                )
        );

        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated());

        User userBefore = userRepository.findByEmail(email).orElseThrow();
        assertFalse(userBefore.isEmailVerified());
        assertFalse(userBefore.isWhatsappVerified());
        assertFalse(userBefore.isAccountVerified());

        // 1. Request OTP via WHATSAPP using phone number identifier
        SendOtpRequest sendOtpRequest = new SendOtpRequest(phone, OtpChannel.WHATSAPP, OtpPurpose.REGISTRATION);
        mockMvc.perform(post("/api/auth/otp/send")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sendOtpRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.channel").value("WHATSAPP"))
                .andExpect(jsonPath("$.data.identifier").value(phone));

        // 2. Retrieve generated OTP code
        MvcResult debugResult = mockMvc.perform(get("/api/auth/otp/debug").param("identifier", phone))
                .andExpect(status().isOk())
                .andReturn();
        String otpCode = objectMapper.readTree(debugResult.getResponse().getContentAsString())
                .get("data").get("otpCode").asText();
        assertNotNull(otpCode);

        // 3. Verify OTP via WHATSAPP
        VerifyOtpRequest verifyRequest = new VerifyOtpRequest(phone, otpCode, OtpChannel.WHATSAPP, OtpPurpose.REGISTRATION);
        MvcResult verifyResult = mockMvc.perform(post("/api/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(verifyRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.verified").value(true))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();

        JsonNode verifyNode = objectMapper.readTree(verifyResult.getResponse().getContentAsString());
        assertNotNull(verifyNode.get("data").get("token").asText());

        // 4. Verify entity status
        User userAfter = userRepository.findByEmail(email).orElseThrow();
        assertFalse(userAfter.isEmailVerified());
        assertTrue(userAfter.isWhatsappVerified());
        assertTrue(userAfter.isAccountVerified());
        assertEquals(AccountStatus.ACTIVE, userAfter.getStatus());

        // 5. Immediate login succeeds
        LoginRequest loginRequest = new LoginRequest(email, password);
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));
    }
}

