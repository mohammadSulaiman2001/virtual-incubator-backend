package com.vis.incubator.modules.cms.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vis.incubator.modules.cms.dto.*;
import com.vis.incubator.modules.cms.model.*;
import com.vis.incubator.modules.cms.repository.CmsPageRepository;
import com.vis.incubator.modules.cms.repository.ContactMessageRepository;
import com.vis.incubator.modules.cms.repository.FooterConfigRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * CommandLineRunner that seeds initial data for:
 * 1. Global Footer (en and ar)
 * 2. CMS Static Support Pages (FAQ, Privacy Policy, Terms of Service in en and ar)
 * 3. Sample Contact Us inquiry submissions (NEW and RESOLVED)
 */
@Component
@Order(18)
public class CmsContentDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CmsContentDataSeeder.class);

    private final FooterConfigRepository footerConfigRepository;
    private final CmsPageRepository cmsPageRepository;
    private final ContactMessageRepository contactMessageRepository;
    private final ObjectMapper objectMapper;

    public CmsContentDataSeeder(FooterConfigRepository footerConfigRepository,
                                CmsPageRepository cmsPageRepository,
                                ContactMessageRepository contactMessageRepository,
                                ObjectMapper objectMapper) {
        this.footerConfigRepository = footerConfigRepository;
        this.cmsPageRepository = cmsPageRepository;
        this.contactMessageRepository = contactMessageRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    public void run(String... args) {
        seedGlobalFooter();
        seedStaticSupportPages();
        seedSampleContactMessages();
    }

    private void seedGlobalFooter() {
        if (!footerConfigRepository.existsByLanguageCode("en")) {
            FooterConfigDto enDto = new FooterConfigDto(
                    "en",
                    "Virtual Incubator is the premier ecosystem empowering founders, experienced mentors, and strategic investors to build, scale, and fund next-generation ventures.",
                    List.of(
                            new FooterLinkDto("FAQ", "/pages/faq", "faq"),
                            new FooterLinkDto("Privacy Policy", "/pages/privacy-policy", "privacy-policy"),
                            new FooterLinkDto("Terms of Service", "/pages/terms-of-service", "terms-of-service")
                    ),
                    new FooterContactUsDto(
                            "contact@vis.com",
                            "+966 11 123 4567",
                            "King Fahd Road, Al Olaya, Riyadh, Kingdom of Saudi Arabia",
                            List.of(
                                    new FooterSocialLinkDto("linkedin", "https://linkedin.com/company/virtual-incubator", "linkedin"),
                                    new FooterSocialLinkDto("x", "https://x.com/virtualincubator", "x"),
                                    new FooterSocialLinkDto("whatsapp", "https://wa.me/966111234567", "whatsapp")
                            )
                    ),
                    "© 2027 Virtual Incubator System. All rights reserved."
            );

            try {
                String json = objectMapper.writeValueAsString(enDto);
                FooterConfig config = new FooterConfig("en", json, true, "SYSTEM_SEEDER");
                footerConfigRepository.save(config);
                log.info("Seeded default English Global Footer configuration.");
            } catch (Exception e) {
                log.error("Failed to seed English footer configuration: {}", e.getMessage(), e);
            }
        }

        if (!footerConfigRepository.existsByLanguageCode("ar")) {
            FooterConfigDto arDto = new FooterConfigDto(
                    "ar",
                    "الحاضنة الافتراضية هي المنظومة الرائدة لتمكين رواد الأعمال والمرشدين ذوي الخبرة والمستثمرين الاستراتيجيين لبناء وتطوير وتمويل شركات الجيل القادم.",
                    List.of(
                            new FooterLinkDto("الأسئلة الشائعة", "/pages/faq", "faq"),
                            new FooterLinkDto("سياسة الخصوصية", "/pages/privacy-policy", "privacy-policy"),
                            new FooterLinkDto("شروط الخدمة", "/pages/terms-of-service", "terms-of-service")
                    ),
                    new FooterContactUsDto(
                            "contact@vis.com",
                            "+966 11 123 4567",
                            "طريق الملك فهد، العليا، الرياض، المملكة العربية السعودية",
                            List.of(
                                    new FooterSocialLinkDto("linkedin", "https://linkedin.com/company/virtual-incubator", "linkedin"),
                                    new FooterSocialLinkDto("x", "https://x.com/virtualincubator", "x"),
                                    new FooterSocialLinkDto("whatsapp", "https://wa.me/966111234567", "whatsapp")
                            )
                    ),
                    "© 2027 نظام الحاضنة الافتراضية. جميع الحقوق محفوظة."
            );

            try {
                String json = objectMapper.writeValueAsString(arDto);
                FooterConfig config = new FooterConfig("ar", json, true, "SYSTEM_SEEDER");
                footerConfigRepository.save(config);
                log.info("Seeded default Arabic Global Footer configuration.");
            } catch (Exception e) {
                log.error("Failed to seed Arabic footer configuration: {}", e.getMessage(), e);
            }
        }
    }

    private void seedStaticSupportPages() {
        // 1. FAQ Page (English)
        if (!cmsPageRepository.existsBySlugAndLanguageCode("faq", "en")) {
            List<Map<String, String>> enFaqList = List.of(
                    Map.of(
                            "question", "What is Virtual Incubator?",
                            "answer", "Virtual Incubator is a collaborative digital acceleration platform connecting startup founders with dedicated mentors, corporate partners, and institutional investors."
                    ),
                    Map.of(
                            "question", "Who can join the incubator?",
                            "answer", "Founders leading early-stage tech ventures, experienced mentors with domain expertise, accredited investors, and talent seeking career opportunities."
                    ),
                    Map.of(
                            "question", "How does the mentor matching process work?",
                            "answer", "Our AI-driven matching algorithm pairs ventures with verified mentors based on industry vertical, growth stage, and specific advisory needs."
                    ),
                    Map.of(
                            "question", "Is there any equity fee to participate?",
                            "answer", "Our foundational incubation tracks are equity-free, with specialized venture studio programs providing selective capital investment."
                    )
            );
            savePage("faq", "en", "Frequently Asked Questions", enFaqList);
        }

        // 1. FAQ Page (Arabic)
        if (!cmsPageRepository.existsBySlugAndLanguageCode("faq", "ar")) {
            List<Map<String, String>> arFaqList = List.of(
                    Map.of(
                            "question", "ما هي الحاضنة الافتراضية؟",
                            "answer", "الحاضنة الافتراضية هي منصة تسريع رقمية متكاملة تربط رواد الأعمال بالمرشدين المتخصصين والشركاء والمستثمرين الاستراتيجيين."
                    ),
                    Map.of(
                            "question", "من يمكنه الانضمام إلى الحاضنة؟",
                            "answer", "مؤسسو الشركات الناشئة التقنية، والمرشدون الخبراء، والمستثمرون المعتمدون، والكفاءات الراغبة في الانضمام للشركات الواعدة."
                    ),
                    Map.of(
                            "question", "كيف تعمل آلية مطابقة المرشدين؟",
                            "answer", "تعتمد المنصة على خوارزميات ذكية لمطابقة الشركات مع المرشدين المناسبين بناءً على القطاع ومرحلة النمو والاحتياجات الاستشارية."
                    ),
                    Map.of(
                            "question", "هل تتطلب المشاركة التنازل عن حصص ملكية؟",
                            "answer", "المسارات التأسيسية للحضانة مجانية ولا تتطلب التنازل عن ملكية، بينما تقدم برامج استوديو الشركات استثمارات تمويلية مختارة."
                    )
            );
            savePage("faq", "ar", "الأسئلة الشائعة", arFaqList);
        }

        // 2. Privacy Policy (English)
        if (!cmsPageRepository.existsBySlugAndLanguageCode("privacy-policy", "en")) {
            String enPrivacy = "# Privacy Policy\n\n**Effective Date: January 1, 2027**\n\n"
                    + "Virtual Incubator System ('VIS', 'we', 'our') is committed to protecting your privacy. This Privacy Policy describes how we collect, use, and safeguard personal and venture information when you interact with our platform.\n\n"
                    + "### 1. Information We Collect\nWe collect information you provide directly during registration, profile setup, dynamic onboarding forms, and pitch deck uploads.\n\n"
                    + "### 2. How We Use Information\nWe use your data to facilitate incubator cohort applications, AI mentor matching, investor deal flow, and ecosystem communications.\n\n"
                    + "### 3. Data Protection & Security\nAll sensitive documents, pitch decks, and personal identifiers are encrypted in transit and at rest in compliance with regional data governance regulations.\n\n"
                    + "### 4. Contact Us\nIf you have questions regarding this policy, reach us at privacy@vis.com.";
            savePage("privacy-policy", "en", "Privacy Policy", enPrivacy);
        }

        // 2. Privacy Policy (Arabic)
        if (!cmsPageRepository.existsBySlugAndLanguageCode("privacy-policy", "ar")) {
            String arPrivacy = "# سياسة الخصوصية\n\n**تاريخ السريان: 1 يناير 2027**\n\n"
                    + "يلتزم نظام الحاضنة الافتراضية ('VIS'، 'نحن') بحماية خصوصيتك وبياناتك. توضح هذه السياسة كيفية جمع البيانات واستخدامها وحمايتها عند استخدام منصتنا.\n\n"
                    + "### 1. المعلومات التي نجمعها\nنجمع المعلومات التي تقدمها مباشرة أثناء التسجيل، وتعبئة نماذج الانضمام التفاعلية، ورفع ملفات العروض الاستثمارية.\n\n"
                    + "### 2. كيفية استخدام المعلومات\nنستخدم بياناتك لتسهيل الانضمام للدفعات الحاضنة، والمطابقة الذكية مع المرشدين، وتسهيل التواصل مع المستثمرين.\n\n"
                    + "### 3. حماية البيانات والأمان\nيتم تشفير كافة المستندات والعروض الاستثمارية الحساسة أثناء النقل والتخزين بما يتوافق مع الأنظمة واللوائح المعتمدة.\n\n"
                    + "### 4. التواصل معنا\nلأي استفسارات تتعلق بسياسة الخصوصية، يرجى التواصل عبر privacy@vis.com.";
            savePage("privacy-policy", "ar", "سياسة الخصوصية", arPrivacy);
        }

        // 3. Terms of Service (English)
        if (!cmsPageRepository.existsBySlugAndLanguageCode("terms-of-service", "en")) {
            String enTerms = "# Terms of Service\n\n**Effective Date: January 1, 2027**\n\n"
                    + "Welcome to Virtual Incubator System ('VIS'). By accessing or using our platform, you agree to comply with and be bound by these Terms of Service.\n\n"
                    + "### 1. Account Eligibility & Verification\nAll participants must complete either Email or WhatsApp verification. Ventures and Mentors are subject to manager approval before onboarding.\n\n"
                    + "### 2. Intellectual Property\nFounders retain 100% ownership of their pitch decks, proprietary code, and venture assets shared on VIS.\n\n"
                    + "### 3. Professional Conduct\nMentors, investors, and founders agree to adhere to our community code of conduct and nondisclosure commitments.\n\n"
                    + "### 4. Termination\nWe reserve the right to suspend or deactivate accounts that violate these terms or engage in fraudulent activities.";
            savePage("terms-of-service", "en", "Terms of Service", enTerms);
        }

        // 3. Terms of Service (Arabic)
        if (!cmsPageRepository.existsBySlugAndLanguageCode("terms-of-service", "ar")) {
            String arTerms = "# شروط الخدمة\n\n**تاريخ السريان: 1 يناير 2027**\n\n"
                    + "أهلاً بك في نظام الحاضنة الافتراضية ('VIS'). باستخدامك لمنصتنا، فإنك توافق على الالتزام بشروط الخدمة التالية.\n\n"
                    + "### 1. الأهلية والتحقق من الحساب\nيجب على جميع المستخدمين تأكيد الحساب عبر البريد الإلكتروني أو واتساب. تخضع حسابات الشركات والمرشدين لموافقة إدارة الحاضنة.\n\n"
                    + "### 2. الملكية الفكرية\nيحتفظ رواد الأعمال بكامل حقوق الملكية الفكرية لعروضهم الاستثمارية وأفكارهم ومشاريعهم المشاركة في المنصة.\n\n"
                    + "### 3. السلوك المهني والسرية\nيلتزم المرشدون والمستثمرون ورواد الأعمال بميثاق الشرف المهني والتعهد بالحفاظ على سرية المعلومات الاستثمارية.\n\n"
                    + "### 4. إنهاء الحساب\nتحتفظ الإدارة بحق تعليق أو تعطيل أي حساب ينتهك شروط الاستخدام أو يقوم بممارسات غير مصرح بها.";
            savePage("terms-of-service", "ar", "شروط الخدمة", arTerms);
        }
    }

    private void savePage(String slug, String lang, String title, Object content) {
        try {
            String json = objectMapper.writeValueAsString(content);
            CmsPage page = new CmsPage(slug, lang, title, json, true, "SYSTEM_SEEDER");
            cmsPageRepository.save(page);
            log.info("Seeded static CMS page: slug='{}', lang='{}', title='{}'", slug, lang, title);
        } catch (Exception e) {
            log.error("Failed to seed CMS page '{}' for '{}': {}", slug, lang, e.getMessage(), e);
        }
    }

    private void seedSampleContactMessages() {
        if (contactMessageRepository.count() == 0) {
            // 1. NEW Inquiry
            ContactMessage newMsg = new ContactMessage(
                    "Sara Al-Otaibi",
                    "sara.founder@fintechvision.sa",
                    "+966501234567",
                    "Fintech Venture Application Inquiry for Inaugural Cohort 2027",
                    "Hello VIS Team, We are building an embedded open banking API platform for SMEs in Riyadh. We would like to know if fintech startups in seed stage are eligible for the inaugural cohort and what mentor specializations are available."
            );
            newMsg.setStatus(ContactMessageStatus.NEW);
            contactMessageRepository.save(newMsg);

            // 2. RESOLVED Inquiry
            ContactMessage resolvedMsg = new ContactMessage(
                    "Tariq Mansoor",
                    "tariq.investor@gulfventures.com",
                    "+971509876543",
                    "Investor Partner Network & Deal Flow Access",
                    "Greetings, We are an early-stage venture capital firm based in Dubai. We would like to explore institutional partnership opportunities to evaluate verified deal flow graduating from the incubator."
            );
            resolvedMsg.setStatus(ContactMessageStatus.RESOLVED);
            resolvedMsg.setAdminNotes("Contacted Tariq via email with our investor onboarding deck and scheduled an intro call.");
            resolvedMsg.setHandledBy("manager@vis.com");
            contactMessageRepository.save(resolvedMsg);

            log.info("Seeded 2 sample visitor Contact Us inquiries (1 NEW, 1 RESOLVED).");
        }
    }
}

