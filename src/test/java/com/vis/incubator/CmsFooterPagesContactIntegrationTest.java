package com.vis.incubator;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vis.incubator.modules.auth.dto.LoginRequest;
import com.vis.incubator.modules.cms.config.CmsContentDataSeeder;
import com.vis.incubator.modules.cms.dto.*;
import com.vis.incubator.modules.cms.model.ContactMessage;
import com.vis.incubator.modules.cms.model.ContactMessageStatus;
import com.vis.incubator.modules.cms.repository.CmsPageRepository;
import com.vis.incubator.modules.cms.repository.ContactMessageRepository;
import com.vis.incubator.modules.cms.repository.FooterConfigRepository;
import com.vis.incubator.modules.staff.model.StaffRole;
import com.vis.incubator.modules.staff.model.StaffStatus;
import com.vis.incubator.modules.staff.model.StaffUser;
import com.vis.incubator.modules.staff.repository.StaffUserRepository;
import com.vis.incubator.modules.user.model.AccountStatus;
import com.vis.incubator.modules.user.model.Role;
import com.vis.incubator.modules.user.model.User;
import com.vis.incubator.modules.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class CmsFooterPagesContactIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private FooterConfigRepository footerConfigRepository;

    @Autowired
    private CmsPageRepository cmsPageRepository;

    @Autowired
    private ContactMessageRepository contactMessageRepository;

    @Autowired
    private StaffUserRepository staffUserRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private org.springframework.cache.CacheManager cacheManager;

    @Autowired
    private CmsContentDataSeeder cmsContentDataSeeder;

    private String managerToken;
    private String managerEmail;
    private String ventureToken;

    @BeforeEach
    void setupData() throws Exception {
        if (cacheManager != null) {
            cacheManager.getCacheNames().forEach(name -> {
                org.springframework.cache.Cache cache = cacheManager.getCache(name);
                if (cache != null) {
                    cache.clear();
                }
            });
        }

        footerConfigRepository.deleteAll();
        cmsPageRepository.deleteAll();
        contactMessageRepository.deleteAll();

        // Run seeder to have default state
        cmsContentDataSeeder.run();

        // Setup Staff Manager
        managerEmail = "manager.cms." + UUID.randomUUID() + "@vis.com";
        StaffUser manager = new StaffUser(
                managerEmail,
                passwordEncoder.encode("Password123!"),
                "Operations",
                "Manager",
                "+966500000002",
                StaffRole.MANAGER,
                StaffStatus.ACTIVE
        );
        staffUserRepository.save(manager);

        MvcResult mgrLogin = mockMvc.perform(post("/api/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(managerEmail, "Password123!"))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode mgrJson = objectMapper.readTree(mgrLogin.getResponse().getContentAsString());
        managerToken = mgrJson.path("data").path("token").asText();

        // Setup Ecosystem Venture User (for security barrier checks)
        String ventureEmail = "venture.cms." + UUID.randomUUID() + "@vis.com";
        User venture = new User(
                ventureEmail,
                passwordEncoder.encode("Password123!"),
                "Founder",
                "CEO",
                "+966511111111",
                Role.VENTURE,
                AccountStatus.ACTIVE
        );
        venture.setEmailVerified(true);
        venture.setWhatsappVerified(true);
        userRepository.save(venture);

        MvcResult vLogin = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(ventureEmail, "Password123!"))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode vJson = objectMapper.readTree(vLogin.getResponse().getContentAsString());
        ventureToken = vJson.path("data").path("token").asText();
    }

    @Test
    @DisplayName("1. Public GET /api/cms/footer returns seeded English footer with cache header")
    void testPublicGetFooterDefaultEn() throws Exception {
        mockMvc.perform(get("/api/cms/footer")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("max-age=3600")))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.language").value("en"))
                .andExpect(jsonPath("$.data.company_brief", containsString("Virtual Incubator")))
                .andExpect(jsonPath("$.data.support_links", hasSize(3)))
                .andExpect(jsonPath("$.data.support_links[0].label").value("FAQ"))
                .andExpect(jsonPath("$.data.support_links[0].slug").value("faq"))
                .andExpect(jsonPath("$.data.contact_us.email").value("contact@vis.com"))
                .andExpect(jsonPath("$.data.contact_us.social_links", hasSize(3)))
                .andExpect(jsonPath("$.data.copyright_text", containsString("Virtual Incubator System")));
    }

    @Test
    @DisplayName("2. Public GET /api/cms/footer returns seeded Arabic footer when Accept-Language is ar")
    void testPublicGetFooterArabic() throws Exception {
        mockMvc.perform(get("/api/cms/footer")
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "ar-SA,ar;q=0.9")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.language").value("ar"))
                .andExpect(jsonPath("$.data.company_brief", containsString("الحاضنة الافتراضية")))
                .andExpect(jsonPath("$.data.support_links[0].label").value("الأسئلة الشائعة"))
                .andExpect(jsonPath("$.data.contact_us.address", containsString("الرياض")));
    }

    @Test
    @DisplayName("3. Staff Manager can update Global Footer, and subsequent GET reflects changes")
    void testUpdateFooterByManagerStaff() throws Exception {
        FooterConfigDto updateRequest = new FooterConfigDto(
                "en",
                "Updated incubator company brief for 2027.",
                List.of(
                        new FooterLinkDto("Help & FAQ", "/pages/faq", "faq"),
                        new FooterLinkDto("Data Privacy", "/pages/privacy-policy", "privacy-policy"),
                        new FooterLinkDto("Terms", "/pages/terms-of-service", "terms-of-service")
                ),
                new FooterContactUsDto(
                        "support.help@vis.com",
                        "+966 11 999 8888",
                        "Riyadh Tech Park, Tower 3",
                        List.of(new FooterSocialLinkDto("linkedin", "https://linkedin.com/company/updated", "linkedin"))
                ),
                "© 2027 Updated VIS Copyright."
        );

        mockMvc.perform(put("/api/cms/footer")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.company_brief").value("Updated incubator company brief for 2027."))
                .andExpect(jsonPath("$.data.contact_us.email").value("support.help@vis.com"));

        // Verify public GET returns the updated configuration
        mockMvc.perform(get("/api/cms/footer"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.company_brief").value("Updated incubator company brief for 2027."))
                .andExpect(jsonPath("$.data.contact_us.email").value("support.help@vis.com"))
                .andExpect(jsonPath("$.data.support_links[0].label").value("Help & FAQ"));
    }

    @Test
    @DisplayName("4. PUT /api/cms/footer rejected for unauthenticated visitors and ecosystem users")
    void testUpdateFooterSecurityBarriers() throws Exception {
        FooterConfigDto req = new FooterConfigDto(
                "en",
                "Unauthorized brief update",
                List.of(new FooterLinkDto("FAQ", "/pages/faq", "faq")),
                new FooterContactUsDto("a@b.com", "123", "addr", List.of()),
                "© Copyright"
        );

        // Anonymous user -> 401 Unauthorized
        mockMvc.perform(put("/api/cms/footer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized());

        // Ecosystem user (VENTURE) -> 403 Forbidden
        mockMvc.perform(put("/api/cms/footer")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ventureToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("5. Public GET /api/cms/pages/{slug} retrieves FAQ, Privacy, Terms and handles 404")
    void testPublicGetStaticPages() throws Exception {
        // 1. FAQ in English (contains JSON array of Q&As)
        mockMvc.perform(get("/api/cms/pages/faq"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.slug").value("faq"))
                .andExpect(jsonPath("$.data.language").value("en"))
                .andExpect(jsonPath("$.data.title").value("Frequently Asked Questions"))
                .andExpect(jsonPath("$.data.content", hasSize(4)))
                .andExpect(jsonPath("$.data.content[0].question").value("What is Virtual Incubator?"));

        // 2. FAQ in Arabic
        mockMvc.perform(get("/api/cms/pages/faq")
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "ar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.language").value("ar"))
                .andExpect(jsonPath("$.data.title").value("الأسئلة الشائعة"))
                .andExpect(jsonPath("$.data.content[0].question").value("ما هي الحاضنة الافتراضية؟"));

        // 3. Privacy Policy
        mockMvc.perform(get("/api/cms/pages/privacy-policy"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.slug").value("privacy-policy"))
                .andExpect(jsonPath("$.data.title").value("Privacy Policy"))
                .andExpect(jsonPath("$.data.content", containsString("Effective Date: January 1, 2027")));

        // 4. Terms of Service
        mockMvc.perform(get("/api/cms/pages/terms-of-service"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.slug").value("terms-of-service"))
                .andExpect(jsonPath("$.data.title").value("Terms of Service"))
                .andExpect(jsonPath("$.data.content", containsString("Welcome to Virtual Incubator System")));

        // 5. Non-existent slug -> 404
        mockMvc.perform(get("/api/cms/pages/non-existent-unknown-page"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("6. Staff Manager can update CMS Static Support Page")
    void testUpdateStaticPageByManagerStaff() throws Exception {
        UpdateCmsPageRequest updateReq = new UpdateCmsPageRequest(
                "Updated Privacy Policy 2027",
                "### Updated Privacy Terms\nAll data is protected under the latest cybersecurity standards.",
                true,
                "en"
        );

        mockMvc.perform(put("/api/cms/pages/privacy-policy")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.title").value("Updated Privacy Policy 2027"))
                .andExpect(jsonPath("$.data.updated_by").value(managerEmail));

        // Follow-up GET confirms updated content
        mockMvc.perform(get("/api/cms/pages/privacy-policy"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("Updated Privacy Policy 2027"))
                .andExpect(jsonPath("$.data.content", containsString("latest cybersecurity standards")));
    }

    @Test
    @DisplayName("7. Public POST /api/cms/contact-messages validates input and creates NEW inquiry")
    void testPublicSubmitContactMessageAndValidation() throws Exception {
        // Invalid request (missing full name and invalid email)
        CreateContactMessageRequest invalidReq = new CreateContactMessageRequest(
                "",
                "invalid-email-address",
                "123",
                "",
                ""
        );

        mockMvc.perform(post("/api/cms/contact-messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidReq)))
                .andExpect(status().isBadRequest());

        // Valid request in English
        CreateContactMessageRequest validReq = new CreateContactMessageRequest(
                "Fahad Al-Khatib",
                "fahad.founder@iotscale.sa",
                "+966555444333",
                "Hardware IoT Acceleration Track Inquiry",
                "We are developing Smart City IoT sensors in Dammam and would like to know if technical lab equipment is provided."
        );

        mockMvc.perform(post("/api/cms/contact-messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message", containsString("Thank you for contacting us")))
                .andExpect(jsonPath("$.data.full_name").value("Fahad Al-Khatib"))
                .andExpect(jsonPath("$.data.email").value("fahad.founder@iotscale.sa"))
                .andExpect(jsonPath("$.data.status").value("NEW"));

        // Valid request in Arabic with Accept-Language header
        CreateContactMessageRequest arReq = new CreateContactMessageRequest(
                "عبدالله الشمري",
                "abdullah.mentor@advisor.sa",
                "+966500112233",
                "استفسار عن الانضمام لشبكة المرشدين",
                "أود الاستفسار عن الشروط المطلوبة للانضمام كمرشد معتمد في مجال الذكاء الاصطناعي."
        );

        mockMvc.perform(post("/api/cms/contact-messages")
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "ar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(arReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message", containsString("شكراً لتواصلك معنا")))
                .andExpect(jsonPath("$.data.status").value("NEW"));
    }

    @Test
    @DisplayName("8. Staff GET /api/cms/contact-messages lists inquiries with status filter and pagination")
    void testStaffGetAndFilterContactMessages() throws Exception {
        // Unauthenticated -> 401
        mockMvc.perform(get("/api/cms/contact-messages"))
                .andExpect(status().isUnauthorized());

        // Ecosystem user -> 403
        mockMvc.perform(get("/api/cms/contact-messages")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ventureToken))
                .andExpect(status().isForbidden());

        // Staff Manager -> 200, checks seeded records
        mockMvc.perform(get("/api/cms/contact-messages?page=0&size=20")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content", hasSize(greaterThanOrEqualTo(2))));

        // Filter status=NEW
        mockMvc.perform(get("/api/cms/contact-messages?status=NEW")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[*].status", everyItem(is("NEW"))));

        // Filter status=RESOLVED
        mockMvc.perform(get("/api/cms/contact-messages?status=RESOLVED")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[*].status", everyItem(is("RESOLVED"))));
    }

    @Test
    @DisplayName("9. Staff PATCH /api/cms/contact-messages/{id}/status updates inquiry and records handled_by")
    void testStaffPatchContactMessageStatus() throws Exception {
        // Retrieve seeded NEW message
        ContactMessage newMsg = contactMessageRepository.findAll().stream()
                .filter(m -> m.getStatus() == ContactMessageStatus.NEW)
                .findFirst()
                .orElseThrow();

        UpdateContactMessageStatusRequest patchReq = new UpdateContactMessageStatusRequest(
                ContactMessageStatus.IN_PROGRESS,
                "Assigned to incubator venture intake team for follow up."
        );

        mockMvc.perform(patch("/api/cms/contact-messages/" + newMsg.getId() + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(patchReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(newMsg.getId()))
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.data.admin_notes").value("Assigned to incubator venture intake team for follow up."))
                .andExpect(jsonPath("$.data.handled_by").value(managerEmail));

        // Confirm database persistence
        ContactMessage reloaded = contactMessageRepository.findById(newMsg.getId()).orElseThrow();
        assertEquals(ContactMessageStatus.IN_PROGRESS, reloaded.getStatus());
        assertEquals(managerEmail, reloaded.getHandledBy());
    }
}

