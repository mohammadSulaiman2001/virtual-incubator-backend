package com.vis.incubator;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vis.incubator.modules.auth.dto.LoginRequest;
import com.vis.incubator.modules.cms.config.HomeCmsDataSeeder;
import com.vis.incubator.modules.cms.dto.HomePageLayoutDto;
import com.vis.incubator.modules.cms.dto.HomePageModuleDto;
import com.vis.incubator.modules.cms.model.HomeConfig;
import com.vis.incubator.modules.cms.repository.HomeConfigRepository;
import com.vis.incubator.modules.user.model.AccountStatus;
import com.vis.incubator.modules.user.model.Role;
import com.vis.incubator.modules.user.model.User;
import com.vis.incubator.modules.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class HomeCmsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private com.vis.incubator.modules.staff.repository.StaffUserRepository staffUserRepository;

    @Autowired
    private HomeConfigRepository homeConfigRepository;

    @Autowired
    private HomeCmsDataSeeder homeCmsDataSeeder;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${app.storage.upload-dir:./target/uploads-test}")
    private String uploadDir;

    private String managerToken;
    private String ventureToken;

    @BeforeEach
    void setupTokens() throws Exception {
        homeConfigRepository.deleteAll();
        homeCmsDataSeeder.run();

        // Manager Staff User
        String managerEmail = "manager.home." + UUID.randomUUID() + "@vis.com";
        com.vis.incubator.modules.staff.model.StaffUser manager = new com.vis.incubator.modules.staff.model.StaffUser(
                managerEmail,
                passwordEncoder.encode("Password123!"),
                "CMS",
                "Manager",
                "+966500000001",
                com.vis.incubator.modules.staff.model.StaffRole.MANAGER,
                com.vis.incubator.modules.staff.model.StaffStatus.ACTIVE
        );
        staffUserRepository.save(manager);

        MvcResult mgrLogin = mockMvc.perform(post("/api/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(managerEmail, "Password123!"))))
                .andExpect(status().isOk())
                .andReturn();
        managerToken = objectMapper.readTree(mgrLogin.getResponse().getContentAsString())
                .path("data").path("token").asText();

        // Venture User (Non-manager)
        String ventureEmail = "venture.founder." + UUID.randomUUID() + "@vis.com";
        User venture = new User(ventureEmail, passwordEncoder.encode("Password123!"), "Venture", "Founder", "+966500000002", Role.VENTURE, AccountStatus.ACTIVE);
        venture.setEmailVerified(true);
        userRepository.save(venture);

        MvcResult vLogin = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(ventureEmail, "Password123!"))))
                .andExpect(status().isOk())
                .andReturn();
        ventureToken = objectMapper.readTree(vLogin.getResponse().getContentAsString())
                .path("data").path("token").asText();
    }

    @Test
    @DisplayName("1. Public GET /api/cms/home (All 6 Modules in Order with Eager/Lazy Strategy)")
    void testGetPublicHomeLayoutDefaultEnglish() throws Exception {
        mockMvc.perform(get("/api/cms/home")
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.layout_version").value("v2.1-lazy"))
                .andExpect(jsonPath("$.data.language").value("en"))
                .andExpect(jsonPath("$.data.modules", hasSize(6)))
                // Module 1: hero_slider (eager)
                .andExpect(jsonPath("$.data.modules[0].type").value("hero_slider"))
                .andExpect(jsonPath("$.data.modules[0].order").value(1))
                .andExpect(jsonPath("$.data.modules[0].loading_strategy").value("eager"))
                .andExpect(jsonPath("$.data.modules[0].content.slides[0].title").value("Build, Scale, and Succeed Together"))
                .andExpect(jsonPath("$.data.modules[0].content.slides[0].bg_image").value("/uploads/seed/hero-bg.jpg"))
                // Module 2: quick_links (eager)
                .andExpect(jsonPath("$.data.modules[1].type").value("quick_links"))
                .andExpect(jsonPath("$.data.modules[1].order").value(2))
                .andExpect(jsonPath("$.data.modules[1].loading_strategy").value("eager"))
                .andExpect(jsonPath("$.data.modules[1].content.links", hasSize(4)))
                // Module 3: our_services (lazy)
                .andExpect(jsonPath("$.data.modules[2].type").value("our_services"))
                .andExpect(jsonPath("$.data.modules[2].order").value(3))
                .andExpect(jsonPath("$.data.modules[2].loading_strategy").value("lazy"))
                .andExpect(jsonPath("$.data.modules[2].content.services", hasSize(3)))
                .andExpect(jsonPath("$.data.modules[2].content.services[0].icon").value("/uploads/seed/service-1.png"))
                // Module 4: inaugural_cohort_countdown (lazy)
                .andExpect(jsonPath("$.data.modules[3].type").value("inaugural_cohort_countdown"))
                .andExpect(jsonPath("$.data.modules[3].order").value(4))
                .andExpect(jsonPath("$.data.modules[3].loading_strategy").value("lazy"))
                .andExpect(jsonPath("$.data.modules[3].content.cohort_name").value("Inaugural Cohort 2027"))
                .andExpect(jsonPath("$.data.modules[3].content.banner_image").value("/uploads/seed/cohort-banner.jpg"))
                // Module 5: user_roles_showcase (lazy)
                .andExpect(jsonPath("$.data.modules[4].type").value("user_roles_showcase"))
                .andExpect(jsonPath("$.data.modules[4].order").value(5))
                .andExpect(jsonPath("$.data.modules[4].loading_strategy").value("lazy"))
                .andExpect(jsonPath("$.data.modules[4].content.roles", hasSize(3)))
                .andExpect(jsonPath("$.data.modules[4].content.roles[0].image_url").value("/uploads/seed/role-venture.png"))
                // Module 6: strategic_partners_tech_stack (lazy)
                .andExpect(jsonPath("$.data.modules[5].type").value("strategic_partners_tech_stack"))
                .andExpect(jsonPath("$.data.modules[5].order").value(6))
                .andExpect(jsonPath("$.data.modules[5].loading_strategy").value("lazy"))
                .andExpect(jsonPath("$.data.modules[5].content.section_title").value("Strategic Partners & Tech Stack"))
                .andExpect(jsonPath("$.data.modules[5].content.partners", hasSize(3)))
                .andExpect(jsonPath("$.data.modules[5].content.partners[0].logo_url").value("/uploads/seed/partner-ideagist.png"));
    }

    @Test
    @DisplayName("2. Bilingual Support: GET /api/cms/home with Accept-Language: ar")
    void testGetPublicHomeLayoutArabic() throws Exception {
        mockMvc.perform(get("/api/cms/home")
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "ar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.language").value("ar"))
                .andExpect(jsonPath("$.data.layout_version").value("v2.1-lazy"))
                .andExpect(jsonPath("$.data.modules", hasSize(6)))
                .andExpect(jsonPath("$.data.modules[0].content.slides[0].title").value(containsString("ابنِ، انطلق، وانجح معنا")))
                .andExpect(jsonPath("$.data.modules[1].content.links[0].label").value("قدّم مشروعك الناشئ"))
                .andExpect(jsonPath("$.data.modules[3].content.cohort_name").value("الدفعة الافتتاحية 2027"))
                .andExpect(jsonPath("$.data.modules[5].content.section_title").value("الشركاء الاستراتيجيون والبنية التقنية"));
    }

    @Test
    @DisplayName("3. Bilingual Support via Query Param: GET /api/cms/home?lang=ar")
    void testGetPublicHomeLayoutViaQueryParam() throws Exception {
        mockMvc.perform(get("/api/cms/home?lang=ar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.language").value("ar"))
                .andExpect(jsonPath("$.data.modules[0].content.slides[0].title").value(containsString("ابنِ، انطلق، وانجح معنا")))
                .andExpect(jsonPath("$.data.modules[3].content.cohort_name").value("الدفعة الافتتاحية 2027"));
    }

    @Test
    @DisplayName("4. Auto-Expire Countdown Module Logic")
    void testAutoExpireCountdownModule() throws Exception {
        // Save layout with an expired countdown module (target_datetime in 2020) and auto_hide_when_expired = true
        List<HomePageModuleDto> modulesWithExpired = new ArrayList<>();
        modulesWithExpired.add(new HomePageModuleDto("hero_slider", 1, "eager", Map.of("title", "Hero")));
        modulesWithExpired.add(new HomePageModuleDto("inaugural_cohort_countdown", 2, "lazy", Map.of(
                "cohort_name", "Expired Cohort 2020",
                "target_datetime", "2020-01-01T00:00:00Z",
                "auto_hide_when_expired", true
        )));
        modulesWithExpired.add(new HomePageModuleDto("quick_links", 3, "lazy", Map.of("links", List.of())));

        HomePageLayoutDto layoutDto = new HomePageLayoutDto("v2.1-lazy", "en", modulesWithExpired);
        String json = objectMapper.writeValueAsString(layoutDto);
        HomeConfig enConfig = homeConfigRepository.findByLanguageCode("en").orElseThrow();
        enConfig.setLayoutJson(json);
        homeConfigRepository.save(enConfig);

        // GET /api/cms/home should automatically filter out the expired countdown module
        mockMvc.perform(get("/api/cms/home")
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.modules", hasSize(2)))
                .andExpect(jsonPath("$.data.modules[0].type").value("hero_slider"))
                .andExpect(jsonPath("$.data.modules[1].type").value("quick_links"));

        // If auto_hide_when_expired = false, it should NOT be excluded
        modulesWithExpired.set(1, new HomePageModuleDto("inaugural_cohort_countdown", 2, "lazy", Map.of(
                "cohort_name", "Expired But Shown Cohort 2020",
                "target_datetime", "2020-01-01T00:00:00Z",
                "auto_hide_when_expired", false
        )));
        enConfig.setLayoutJson(objectMapper.writeValueAsString(new HomePageLayoutDto("v2.1-lazy", "en", modulesWithExpired)));
        homeConfigRepository.save(enConfig);

        mockMvc.perform(get("/api/cms/home")
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.modules", hasSize(3)));
    }

    @Test
    @DisplayName("5. Manager Updates Home Layout (PUT /api/cms/home)")
    void testManagerUpdateHomeLayout() throws Exception {
        List<HomePageModuleDto> updatedModules = new ArrayList<>();
        updatedModules.add(new HomePageModuleDto(
                "hero_slider",
                1,
                "eager",
                Map.of("slides", List.of(Map.of(
                        "title", "Next Generation Innovation Hub",
                        "subtitle", "Accelerating the top 1% startups in the MENA region.",
                        "bg_image", "/uploads/seed/hero-custom.jpg",
                        "cta_link", "/programs/accelerator"
                )))
        ));
        updatedModules.add(new HomePageModuleDto(
                "our_services",
                2,
                "lazy",
                Map.of("services", List.of(Map.of(
                        "title", "AI Commercialization",
                        "summary", "Transforming deeptech research into high-growth market offerings.",
                        "details_url", "/services/ai",
                        "icon", "/uploads/seed/service-ai.png"
                )))
        ));

        HomePageLayoutDto updateRequest = new HomePageLayoutDto("v2.2-lazy", "en", updatedModules);

        mockMvc.perform(put("/api/cms/home")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.layout_version").value("v2.2-lazy"))
                .andExpect(jsonPath("$.data.modules", hasSize(2)))
                .andExpect(jsonPath("$.data.modules[0].content.slides[0].title").value("Next Generation Innovation Hub"));

        // Verify public GET reflects updated layout
        mockMvc.perform(get("/api/cms/home")
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.layout_version").value("v2.2-lazy"))
                .andExpect(jsonPath("$.data.modules[0].content.slides[0].title").value("Next Generation Innovation Hub"));
    }

    @Test
    @DisplayName("6. Access Control: Non-manager forbidden from PUT /api/cms/home")
    void testNonManagerForbiddenFromUpdatingHomeLayout() throws Exception {
        HomePageLayoutDto dummy = new HomePageLayoutDto("v2.1-lazy", List.of(
                new HomePageModuleDto("hero_slider", 1, "eager", Map.of("slides", List.of()))
        ));

        // Venture role attempt
        mockMvc.perform(put("/api/cms/home")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ventureToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dummy)))
                .andExpect(status().isForbidden());

        // Anonymous attempt
        mockMvc.perform(put("/api/cms/home")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dummy)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("7. Pluggable Image Upload & Validation (POST /api/cms/upload)")
    void testImageUploadAndStrictValidation() throws Exception {
        // Valid PNG upload (< 2MB)
        MockMultipartFile validImage = new MockMultipartFile(
                "file",
                "custom-banner.png",
                "image/png",
                new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A}
        );

        mockMvc.perform(multipart("/api/cms/upload")
                        .file(validImage)
                        .param("folder", "cms")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.url", startsWith("/uploads/cms/")))
                .andExpect(jsonPath("$.data.file_name").value("custom-banner.png"));

        // Invalid format: .txt upload
        MockMultipartFile invalidFormat = new MockMultipartFile(
                "file",
                "malicious.txt",
                "text/plain",
                "plain text content".getBytes()
        );

        mockMvc.perform(multipart("/api/cms/upload")
                        .file(invalidFormat)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        // Oversized file > 2MB
        byte[] oversizedBytes = new byte[2 * 1024 * 1024 + 1024]; // 2MB + 1KB
        MockMultipartFile oversizedFile = new MockMultipartFile(
                "file",
                "large-image.png",
                "image/png",
                oversizedBytes
        );

        mockMvc.perform(multipart("/api/cms/upload")
                        .file(oversizedFile)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("8. Seeded Starter Photos in ./uploads/seed/ Physically Generated and Accessible via HTTP")
    void testSeededStarterImagesGeneratedAndAccessible() throws Exception {
        Path seedDir = Paths.get(uploadDir).resolve("seed").toAbsolutePath().normalize();
        assertTrue(Files.exists(seedDir.resolve("hero-bg.jpg")), "seed/hero-bg.jpg must exist");
        assertTrue(Files.exists(seedDir.resolve("service-1.png")), "seed/service-1.png must exist");
        assertTrue(Files.exists(seedDir.resolve("service-2.png")), "seed/service-2.png must exist");
        assertTrue(Files.exists(seedDir.resolve("service-3.png")), "seed/service-3.png must exist");
        assertTrue(Files.exists(seedDir.resolve("cohort-banner.jpg")), "seed/cohort-banner.jpg must exist");
        assertTrue(Files.exists(seedDir.resolve("role-venture.png")), "seed/role-venture.png must exist");
        assertTrue(Files.exists(seedDir.resolve("role-mentor.png")), "seed/role-mentor.png must exist");
        assertTrue(Files.exists(seedDir.resolve("role-investor.png")), "seed/role-investor.png must exist");
        assertTrue(Files.exists(seedDir.resolve("partner-ideagist.png")), "seed/partner-ideagist.png must exist");
        assertTrue(Files.exists(seedDir.resolve("partner-cloud.png")), "seed/partner-cloud.png must exist");
        assertTrue(Files.exists(seedDir.resolve("partner-university.png")), "seed/partner-university.png must exist");

        // Verify HTTP serving at /uploads/seed/cohort-banner.jpg
        mockMvc.perform(get("/uploads/seed/cohort-banner.jpg"))
                .andExpect(status().isOk());
    }
}
