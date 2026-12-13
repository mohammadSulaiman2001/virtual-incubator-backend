package com.vis.incubator.modules.cms.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vis.incubator.modules.cms.dto.HomePageLayoutDto;
import com.vis.incubator.modules.cms.dto.HomePageModuleDto;
import com.vis.incubator.modules.cms.model.HomeConfig;
import com.vis.incubator.modules.cms.repository.HomeConfigRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * CommandLineRunner that ensures the frontend team instantly has working data:
 * 1. Generates physical starter placeholder images in `./uploads/seed/` on application startup.
 * 2. Seeds default bilingual (en and ar) 6-module home page configurations into MySQL if empty or outdated.
 */
@Component
@Order(15)
public class HomeCmsDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(HomeCmsDataSeeder.class);

    private final HomeConfigRepository homeConfigRepository;
    private final ObjectMapper objectMapper;
    private final String uploadDir;

    public HomeCmsDataSeeder(HomeConfigRepository homeConfigRepository,
                             ObjectMapper objectMapper,
                             @Value("${app.storage.upload-dir:./uploads}") String uploadDir) {
        this.homeConfigRepository = homeConfigRepository;
        this.objectMapper = objectMapper;
        this.uploadDir = uploadDir;
    }

    @Override
    public void run(String... args) {
        seedPlaceholderImages();
        seedBilingualHomeConfigs();
    }

    /**
     * Seeds initial starter images in the `./uploads/seed/` directory so that all
     * CMS-referenced images return HTTP 200 OK valid images immediately.
     */
    private void seedPlaceholderImages() {
        try {
            Path rootDir = Paths.get(uploadDir).toAbsolutePath().normalize();
            Path seedDir = rootDir.resolve("seed").normalize();

            Files.createDirectories(rootDir);
            Files.createDirectories(seedDir);

            // 1. Hero background
            createPlaceholderImage(seedDir.resolve("hero-bg.jpg"), 1200, 600,
                    new Color(15, 23, 42), "Virtual Incubator Ecosystem", "jpg");
            createPlaceholderImage(rootDir.resolve("hero-bg.jpg"), 1200, 600,
                    new Color(15, 23, 42), "Virtual Incubator Ecosystem", "jpg");

            // 2. Services icons
            createPlaceholderImage(seedDir.resolve("service-1.png"), 256, 256,
                    new Color(37, 99, 235), "Venture Acceleration", "png");
            createPlaceholderImage(seedDir.resolve("service-2.png"), 256, 256,
                    new Color(13, 148, 136), "Expert Mentorship", "png");
            createPlaceholderImage(seedDir.resolve("service-3.png"), 256, 256,
                    new Color(79, 70, 229), "Investor Matching", "png");

            createPlaceholderImage(rootDir.resolve("service-1.png"), 256, 256,
                    new Color(37, 99, 235), "Venture Acceleration", "png");
            createPlaceholderImage(rootDir.resolve("service-2.png"), 256, 256,
                    new Color(13, 148, 136), "Expert Mentorship", "png");
            createPlaceholderImage(rootDir.resolve("service-3.png"), 256, 256,
                    new Color(79, 70, 229), "Investor Matching", "png");

            // 3. Cohort countdown banner
            createPlaceholderImage(seedDir.resolve("cohort-banner.jpg"), 1200, 450,
                    new Color(76, 29, 149), "Inaugural Cohort 2027", "jpg");
            createPlaceholderImage(rootDir.resolve("cohort-banner.jpg"), 1200, 450,
                    new Color(76, 29, 149), "Inaugural Cohort 2027", "jpg");

            // 4. User roles showcase images
            createPlaceholderImage(seedDir.resolve("role-venture.png"), 300, 300,
                    new Color(5, 150, 105), "Venture Founder", "png");
            createPlaceholderImage(seedDir.resolve("role-mentor.png"), 300, 300,
                    new Color(124, 58, 237), "Industry Mentor", "png");
            createPlaceholderImage(seedDir.resolve("role-investor.png"), 300, 300,
                    new Color(217, 119, 6), "Angel / VC Investor", "png");

            createPlaceholderImage(rootDir.resolve("role-venture.png"), 300, 300,
                    new Color(5, 150, 105), "Venture Founder", "png");
            createPlaceholderImage(rootDir.resolve("role-mentor.png"), 300, 300,
                    new Color(124, 58, 237), "Industry Mentor", "png");
            createPlaceholderImage(rootDir.resolve("role-investor.png"), 300, 300,
                    new Color(217, 119, 6), "Angel / VC Investor", "png");

            // 5. Strategic Partners & Tech Stack logos
            createPlaceholderImage(seedDir.resolve("partner-ideagist.png"), 320, 120,
                    new Color(30, 41, 59), "IdeaGist", "png");
            createPlaceholderImage(seedDir.resolve("partner-cloud.png"), 320, 120,
                    new Color(2, 132, 199), "Cloud Tech Stack", "png");
            createPlaceholderImage(seedDir.resolve("partner-university.png"), 320, 120,
                    new Color(180, 83, 9), "University Hub", "png");

            createPlaceholderImage(rootDir.resolve("partner-ideagist.png"), 320, 120,
                    new Color(30, 41, 59), "IdeaGist", "png");
            createPlaceholderImage(rootDir.resolve("partner-cloud.png"), 320, 120,
                    new Color(2, 132, 199), "Cloud Tech Stack", "png");
            createPlaceholderImage(rootDir.resolve("partner-university.png"), 320, 120,
                    new Color(180, 83, 9), "University Hub", "png");

        } catch (Exception ex) {
            log.warn("Failed to complete placeholder images seeding: {}", ex.getMessage());
        }
    }

    private void createPlaceholderImage(Path targetPath, int width, int height, Color bgColor, String label, String format) {
        if (Files.exists(targetPath)) {
            return;
        }

        try {
            BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(bgColor);
            g.fillRect(0, 0, width, height);

            // Subtle inner border
            g.setColor(new Color(255, 255, 255, 60));
            g.drawRect(8, 8, width - 16, height - 16);

            // Centered text
            g.setColor(Color.WHITE);
            Font font = new Font("SansSerif", Font.BOLD, Math.max(13, width / 20));
            g.setFont(font);
            FontMetrics fm = g.getFontMetrics();
            int x = (width - fm.stringWidth(label)) / 2;
            int y = (height - fm.getHeight()) / 2 + fm.getAscent();
            g.drawString(label, Math.max(10, x), y);
            g.dispose();

            ImageIO.write(image, format, targetPath.toFile());
            log.info("Generated physical starter image at {}", targetPath);
        } catch (Throwable t) {
            log.warn("AWT image generation fallback for {}: {}", targetPath.getFileName(), t.getMessage());
            writeFallbackMinimalImage(targetPath, format);
        }
    }

    private void writeFallbackMinimalImage(Path targetPath, String format) {
        try {
            if ("jpg".equalsIgnoreCase(format) || "jpeg".equalsIgnoreCase(format)) {
                byte[] minimalJpg = new byte[] {
                        (byte)0xFF, (byte)0xD8, (byte)0xFF, (byte)0xE0, 0x00, 0x10, 0x4A, 0x46, 0x49, 0x46, 0x00, 0x01, 0x01, 0x01, 0x00, 0x48,
                        0x00, 0x48, 0x00, 0x00, (byte)0xFF, (byte)0xDB, 0x00, 0x43, 0x00, 0x08, 0x06, 0x06, 0x07, 0x06, 0x05, 0x08,
                        0x07, 0x07, 0x07, 0x09, 0x09, 0x08, 0x0A, 0x0C, 0x14, 0x0D, 0x0C, 0x0B, 0x0B, 0x0C, 0x19, 0x12,
                        0x13, 0x0F, 0x14, 0x1D, 0x1A, 0x1F, 0x1E, 0x1D, 0x1A, 0x1C, 0x1C, 0x20, 0x24, 0x2E, 0x27, 0x20,
                        0x22, 0x2C, 0x23, 0x1C, 0x1C, 0x28, 0x37, 0x29, 0x2C, 0x30, 0x31, 0x34, 0x34, 0x34, 0x1F, 0x27,
                        0x39, 0x3D, 0x38, 0x32, 0x3C, 0x2E, 0x33, 0x34, 0x32, (byte)0xFF, (byte)0xC0, 0x00, 0x0B, 0x08, 0x00,
                        0x01, 0x00, 0x01, 0x01, 0x01, 0x11, 0x00, (byte)0xFF, (byte)0xC4, 0x00, 0x1F, 0x00, 0x00, 0x01, 0x05,
                        0x01, 0x01, 0x01, 0x01, 0x01, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x01, 0x02,
                        0x03, 0x04, 0x05, 0x06, 0x07, 0x08, 0x09, 0x0A, 0x0B, (byte)0xFF, (byte)0xDA, 0x00, 0x08, 0x01, 0x01,
                        0x00, 0x00, 0x3F, 0x00, (byte)0xBF, 0x00, (byte)0xFF, (byte)0xD9
                };
                Files.write(targetPath, minimalJpg);
            } else {
                byte[] minimalPng = new byte[] {
                        (byte)0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52,
                        0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x01, 0x08, 0x06, 0x00, 0x00, 0x00, 0x1F, 0x15, (byte)0xC4,
                        (byte)0x89, 0x00, 0x00, 0x00, 0x0A, 0x49, 0x44, 0x41, 0x54, 0x78, (byte)0x9C, 0x63, 0x00, 0x01, 0x00,
                        0x00, 0x05, 0x00, 0x01, 0x0D, 0x0A, 0x2D, (byte)0xB4, 0x00, 0x00, 0x00, 0x00, 0x49, 0x45, 0x4E, 0x44,
                        (byte)0xAE, 0x42, 0x60, (byte)0x82
                };
                Files.write(targetPath, minimalPng);
            }
            log.info("Written binary minimal image placeholder: {}", targetPath.getFileName());
        } catch (IOException e) {
            log.warn("Could not write minimal binary fallback: {}", e.getMessage());
        }
    }

    /**
     * Seeds or updates default bilingual home configurations into the home_configs MySQL/MariaDB table.
     * Ensures all 6 modules exist in order.
     */
    private void seedBilingualHomeConfigs() {
        // 1. English Seed
        Optional<HomeConfig> existingEnOpt = homeConfigRepository.findByLanguageCode("en");
        if (existingEnOpt.isEmpty() || !existingEnOpt.get().getLayoutJson().contains("inaugural_cohort_countdown")) {
            HomePageLayoutDto enLayout = createDefaultEnglishLayout();
            try {
                String json = objectMapper.writeValueAsString(enLayout);
                HomeConfig enConfig = existingEnOpt.orElseGet(() -> new HomeConfig("en", "v2.1-lazy", json, true, "SYSTEM_SEEDER"));
                enConfig.setLayoutVersion("v2.1-lazy");
                enConfig.setLayoutJson(json);
                enConfig.setActive(true);
                enConfig.setUpdatedBy("SYSTEM_SEEDER");
                homeConfigRepository.save(enConfig);
                log.info("Seeded/Updated 6-module English home page layout (version: v2.1-lazy)");
            } catch (Exception ex) {
                log.error("Failed to seed English home configuration: {}", ex.getMessage(), ex);
            }
        }

        // 2. Arabic Seed
        Optional<HomeConfig> existingArOpt = homeConfigRepository.findByLanguageCode("ar");
        if (existingArOpt.isEmpty() || !existingArOpt.get().getLayoutJson().contains("inaugural_cohort_countdown")) {
            HomePageLayoutDto arLayout = createDefaultArabicLayout();
            try {
                String json = objectMapper.writeValueAsString(arLayout);
                HomeConfig arConfig = existingArOpt.orElseGet(() -> new HomeConfig("ar", "v2.1-lazy", json, true, "SYSTEM_SEEDER"));
                arConfig.setLayoutVersion("v2.1-lazy");
                arConfig.setLayoutJson(json);
                arConfig.setActive(true);
                arConfig.setUpdatedBy("SYSTEM_SEEDER");
                homeConfigRepository.save(arConfig);
                log.info("Seeded/Updated 6-module Arabic home page layout (version: v2.1-lazy)");
            } catch (Exception ex) {
                log.error("Failed to seed Arabic home configuration: {}", ex.getMessage(), ex);
            }
        }
    }

    private HomePageLayoutDto createDefaultEnglishLayout() {
        List<HomePageModuleDto> modules = new ArrayList<>();

        // Module 1: hero_slider (order 1, eager)
        modules.add(new HomePageModuleDto(
                "hero_slider",
                1,
                "eager",
                Map.of(
                        "slides", List.of(
                                Map.of(
                                        "title", "Build, Scale, and Succeed Together",
                                        "subtitle", "The ultimate virtual ecosystem connecting Ventures, Mentors, and Investors.",
                                        "bg_image", "/uploads/seed/hero-bg.jpg",
                                        "cta_link", "/signup"
                                )
                        )
                )
        ));

        // Module 2: quick_links (order 2, eager)
        modules.add(new HomePageModuleDto(
                "quick_links",
                2,
                "eager",
                Map.of(
                        "links", List.of(
                                Map.of("label", "Pitch Your Startup", "url", "/signup?role=VENTURE", "icon", "rocket"),
                                Map.of("label", "Become a Mentor", "url", "/signup?role=MENTOR", "icon", "handshake"),
                                Map.of("label", "Explore Investment", "url", "/signup?role=INVESTOR", "icon", "chart"),
                                Map.of("label", "Our Programs", "url", "/programs", "icon", "compass")
                        )
                )
        ));

        // Module 3: our_services (order 3, lazy)
        modules.add(new HomePageModuleDto(
                "our_services",
                3,
                "lazy",
                Map.of(
                        "services", List.of(
                                Map.of(
                                        "title", "Venture Acceleration & Seed Support",
                                        "summary", "Comprehensive guidance to refine your business model and prepare for venture capital readiness.",
                                        "details_url", "/services/venture-acceleration",
                                        "icon", "/uploads/seed/service-1.png"
                                ),
                                Map.of(
                                        "title", "1-on-1 Expert Mentorship",
                                        "summary", "Direct access to global industry leaders and specialists who provide tailored coaching.",
                                        "details_url", "/services/expert-mentorship",
                                        "icon", "/uploads/seed/service-2.png"
                                ),
                                Map.of(
                                        "title", "Investor Matching & Demo Days",
                                        "summary", "Exclusive networking events connecting high-growth startups directly with active funds.",
                                        "details_url", "/services/investor-matching",
                                        "icon", "/uploads/seed/service-3.png"
                                )
                        )
                )
        ));

        // Module 4: inaugural_cohort_countdown (order 4, lazy)
        modules.add(new HomePageModuleDto(
                "inaugural_cohort_countdown",
                4,
                "lazy",
                Map.of(
                        "cohort_name", "Inaugural Cohort 2027",
                        "headline", "Applications Close Soon",
                        "description", "Secure your spot in our first virtual incubation batch and get matched with founding mentors.",
                        "target_datetime", "2027-03-31T23:59:59Z",
                        "auto_hide_when_expired", true,
                        "cta_text", "Apply as a Venture",
                        "cta_link", "/signup?role=VENTURE",
                        "banner_image", "/uploads/seed/cohort-banner.jpg"
                )
        ));

        // Module 5: user_roles_showcase (order 5, lazy)
        modules.add(new HomePageModuleDto(
                "user_roles_showcase",
                5,
                "lazy",
                Map.of(
                        "roles", List.of(
                                Map.of(
                                        "role_key", "VENTURE",
                                        "title", "Venture",
                                        "description", "Turn your innovative idea into a scalable business. Gain access to resources and funding pipelines.",
                                        "signup_url", "/signup?role=VENTURE",
                                        "image_url", "/uploads/seed/role-venture.png"
                                ),
                                Map.of(
                                        "role_key", "MENTOR",
                                        "title", "Mentor",
                                        "description", "Share your expertise, guide ambitious founders, and help shape breakthrough companies.",
                                        "signup_url", "/signup?role=MENTOR",
                                        "image_url", "/uploads/seed/role-mentor.png"
                                ),
                                Map.of(
                                        "role_key", "INVESTOR",
                                        "title", "Investor",
                                        "description", "Discover vetted, early-stage startups primed for growth and review curated pitch decks.",
                                        "signup_url", "/signup?role=INVESTOR",
                                        "image_url", "/uploads/seed/role-investor.png"
                                )
                        )
                )
        ));

        // Module 6: strategic_partners_tech_stack (order 6, lazy)
        modules.add(new HomePageModuleDto(
                "strategic_partners_tech_stack",
                6,
                "lazy",
                Map.of(
                        "section_title", "Strategic Partners & Tech Stack",
                        "subtitle", "Backed by leading academic, cloud, and startup ecosystem partners.",
                        "partners", List.of(
                                Map.of(
                                        "name", "IdeaGist",
                                        "category", "ECOSYSTEM_PARTNER",
                                        "logo_url", "/uploads/seed/partner-ideagist.png",
                                        "website_url", "https://ideagist.com"
                                ),
                                Map.of(
                                        "name", "Cloud Infrastructure Partner",
                                        "category", "TECH_STACK",
                                        "logo_url", "/uploads/seed/partner-cloud.png",
                                        "website_url", "https://aws.amazon.com"
                                ),
                                Map.of(
                                        "name", "University Innovation Hub",
                                        "category", "ACADEMIC_PARTNER",
                                        "logo_url", "/uploads/seed/partner-university.png",
                                        "website_url", "https://example.edu"
                                )
                        )
                )
        ));

        return new HomePageLayoutDto("v2.1-lazy", "en", modules);
    }

    private HomePageLayoutDto createDefaultArabicLayout() {
        List<HomePageModuleDto> modules = new ArrayList<>();

        // Module 1: hero_slider (order 1, eager)
        modules.add(new HomePageModuleDto(
                "hero_slider",
                1,
                "eager",
                Map.of(
                        "slides", List.of(
                                Map.of(
                                        "title", "ابنِ، انطلق، وانجح معنا",
                                        "subtitle", "المنظومة الافتراضية المتكاملة التي تجمع رواد الأعمال، المرشدين، والمستثمرين في بيئة واحدة.",
                                        "bg_image", "/uploads/seed/hero-bg.jpg",
                                        "cta_link", "/signup"
                                )
                        )
                )
        ));

        // Module 2: quick_links (order 2, eager)
        modules.add(new HomePageModuleDto(
                "quick_links",
                2,
                "eager",
                Map.of(
                        "links", List.of(
                                Map.of("label", "قدّم مشروعك الناشئ", "url", "/signup?role=VENTURE", "icon", "rocket"),
                                Map.of("label", "انضم كمرشد خبير", "url", "/signup?role=MENTOR", "icon", "handshake"),
                                Map.of("label", "استكشف فرص الاستثمار", "url", "/signup?role=INVESTOR", "icon", "chart"),
                                Map.of("label", "برامجنا ومساراتنا", "url", "/programs", "icon", "compass")
                        )
                )
        ));

        // Module 3: our_services (order 3, lazy)
        modules.add(new HomePageModuleDto(
                "our_services",
                3,
                "lazy",
                Map.of(
                        "services", List.of(
                                Map.of(
                                        "title", "تسريع المشاريع والدعم الأولي",
                                        "summary", "إرشاد شامل لتطوير نموذج العمل وإعداد شركتك الناشئة لجولات الاستثمار الجريء.",
                                        "details_url", "/services/venture-acceleration",
                                        "icon", "/uploads/seed/service-1.png"
                                ),
                                Map.of(
                                        "title", "جلسات توجيه فردية مع خبراء عالميين",
                                        "summary", "تواصل مباشر مع قادة الصناعة والمتخصصين للحصول على توجيه مخصص لاحتياجات مشروعك.",
                                        "details_url", "/services/expert-mentorship",
                                        "icon", "/uploads/seed/service-2.png"
                                ),
                                Map.of(
                                        "title", "الربط مع المستثمرين وأيام العروض",
                                        "summary", "فعاليات شبكية حصرية تربط الشركات الناشئة الواعدة بصناديق الاستثمار والمستثمرين الملائكيين.",
                                        "details_url", "/services/investor-matching",
                                        "icon", "/uploads/seed/service-3.png"
                                )
                        )
                )
        ));

        // Module 4: inaugural_cohort_countdown (order 4, lazy)
        modules.add(new HomePageModuleDto(
                "inaugural_cohort_countdown",
                4,
                "lazy",
                Map.of(
                        "cohort_name", "الدفعة الافتتاحية 2027",
                        "headline", "باب التقديم يُغلق قريباً",
                        "description", "احجز مقعدك في أول دفعة احتضان افتراضي واحصل على توجيه مخصص من نخبة المرشدين المؤسسين.",
                        "target_datetime", "2027-03-31T23:59:59Z",
                        "auto_hide_when_expired", true,
                        "cta_text", "قدّم الآن كشركة ناشئة",
                        "cta_link", "/signup?role=VENTURE",
                        "banner_image", "/uploads/seed/cohort-banner.jpg"
                )
        ));

        // Module 5: user_roles_showcase (order 5, lazy)
        modules.add(new HomePageModuleDto(
                "user_roles_showcase",
                5,
                "lazy",
                Map.of(
                        "roles", List.of(
                                Map.of(
                                        "role_key", "VENTURE",
                                        "title", "ريادي الأعمال (Venture)",
                                        "description", "حوّل فكرتك المبتكرة إلى مشروع تجاري قابل للنمو مع وصول كامل لشبكات التمويل والدعم.",
                                        "signup_url", "/signup?role=VENTURE",
                                        "image_url", "/uploads/seed/role-venture.png"
                                ),
                                Map.of(
                                        "role_key", "MENTOR",
                                        "title", "مرشد الأعمال (Mentor)",
                                        "description", "شارك خبراتك ووجّه مؤسسي الشركات الطموحين للمساهمة في بناء شركات رائدة.",
                                        "signup_url", "/signup?role=MENTOR",
                                        "image_url", "/uploads/seed/role-mentor.png"
                                ),
                                Map.of(
                                        "role_key", "INVESTOR",
                                        "title", "المستثمر (Investor)",
                                        "description", "اكتشف شركات ناشئة واعدة ومفحوصة مسبقاً، واطلع على العروض الاستثمارية الحصرية.",
                                        "signup_url", "/signup?role=INVESTOR",
                                        "image_url", "/uploads/seed/role-investor.png"
                                )
                        )
                )
        ));

        // Module 6: strategic_partners_tech_stack (order 6, lazy)
        modules.add(new HomePageModuleDto(
                "strategic_partners_tech_stack",
                6,
                "lazy",
                Map.of(
                        "section_title", "الشركاء الاستراتيجيون والبنية التقنية",
                        "subtitle", "بدعم وشراكة مع كبرى المؤسسات الأكاديمية ومزودي السحابة ومنظومات ريادة الأعمال.",
                        "partners", List.of(
                                Map.of(
                                        "name", "IdeaGist",
                                        "category", "ECOSYSTEM_PARTNER",
                                        "logo_url", "/uploads/seed/partner-ideagist.png",
                                        "website_url", "https://ideagist.com"
                                ),
                                Map.of(
                                        "name", "شريك البنية التحتية السحابية",
                                        "category", "TECH_STACK",
                                        "logo_url", "/uploads/seed/partner-cloud.png",
                                        "website_url", "https://aws.amazon.com"
                                ),
                                Map.of(
                                        "name", "مركز الابتكار الجامعي",
                                        "category", "ACADEMIC_PARTNER",
                                        "logo_url", "/uploads/seed/partner-university.png",
                                        "website_url", "https://example.edu"
                                )
                        )
                )
        ));

        return new HomePageLayoutDto("v2.1-lazy", "ar", modules);
    }
}
