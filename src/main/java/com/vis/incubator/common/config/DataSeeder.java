package com.vis.incubator.common.config;

import com.vis.incubator.modules.cms.model.EmailTemplate;
import com.vis.incubator.modules.cms.model.FormFieldType;
import com.vis.incubator.modules.cms.model.RoleFormFieldConfig;
import com.vis.incubator.modules.cms.repository.EmailTemplateRepository;
import com.vis.incubator.modules.cms.repository.RoleFormFieldConfigRepository;
import com.vis.incubator.modules.staff.model.StaffRole;
import com.vis.incubator.modules.staff.model.StaffStatus;
import com.vis.incubator.modules.staff.model.StaffUser;
import com.vis.incubator.modules.staff.repository.StaffUserRepository;
import com.vis.incubator.modules.user.model.AccountStatus;
import com.vis.incubator.modules.user.model.Role;
import com.vis.incubator.modules.user.model.User;
import com.vis.incubator.modules.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Order(10)
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final StaffUserRepository staffUserRepository;
    private final RoleFormFieldConfigRepository formFieldConfigRepository;
    private final EmailTemplateRepository emailTemplateRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.admin-password:Admin@123}")
    private String adminPassword;
    @Value("${app.seed.manager-password:Manager@123}")
    private String managerPassword;

    public DataSeeder(UserRepository userRepository,
                      StaffUserRepository staffUserRepository,
                      RoleFormFieldConfigRepository formFieldConfigRepository,
                      EmailTemplateRepository emailTemplateRepository,
                      PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.staffUserRepository = staffUserRepository;
        this.formFieldConfigRepository = formFieldConfigRepository;
        this.emailTemplateRepository = emailTemplateRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        seedStaffUsers();
        seedFormFields();
        seedEmailTemplates();
    }

    private void seedStaffUsers() {
        // 1. Ensure admin@vis.com exists in staff_users
        if (!staffUserRepository.existsByEmail("admin@vis.com")) {
            StaffUser admin = new StaffUser(
                    "admin@vis.com",
                    passwordEncoder.encode(requiredPassword(adminPassword, "admin")),
                    "System",
                    "Admin",
                    "+1000000001",
                    StaffRole.ADMIN,
                    StaffStatus.ACTIVE
            );
            staffUserRepository.save(admin);
            log.info("Seeded default staff ADMIN in staff_users: admin@vis.com");
        }

        // 2. Ensure manager@vis.com exists in staff_users
        if (!staffUserRepository.existsByEmail("manager@vis.com")) {
            StaffUser manager = new StaffUser(
                    "manager@vis.com",
                    passwordEncoder.encode(requiredPassword(managerPassword, "manager")),
                    "Operations",
                    "Manager",
                    "+1000000002",
                    StaffRole.MANAGER,
                    StaffStatus.ACTIVE
            );
            staffUserRepository.save(manager);
            log.info("Seeded default staff MANAGER in staff_users: manager@vis.com");
        }

        // 3. Purge/block legacy ADMIN and MANAGER accounts from public users table
        userRepository.findByEmail("admin@vis.com").ifPresent(user -> {
            userRepository.delete(user);
            log.info("Purged legacy admin@vis.com from public users table");
        });
        userRepository.findByEmail("manager@vis.com").ifPresent(user -> {
            userRepository.delete(user);
            log.info("Purged legacy manager@vis.com from public users table");
        });
        List<User> legacyAdmins = userRepository.findByRole(Role.ADMIN);
        if (!legacyAdmins.isEmpty()) {
            userRepository.deleteAll(legacyAdmins);
            log.info("Purged {} legacy ADMIN records from public users table", legacyAdmins.size());
        }
        List<User> legacyManagers = userRepository.findByRole(Role.MANAGER);
        if (!legacyManagers.isEmpty()) {
            userRepository.deleteAll(legacyManagers);
            log.info("Purged {} legacy MANAGER records from public users table", legacyManagers.size());
        }
    }

    private String requiredPassword(String password, String account) {
        if (password == null || password.isBlank()) {
            throw new IllegalStateException("A seed password is required for the " + account + " account");
        }
        return password;
    }

    private void seedFormFields() {
        // Seed for LEARNER
        seedFieldIfNotExists(Role.LEARNER, "educationLevel", "Highest Education Level",
                FormFieldType.SELECT, true, null,
                "[\"High School\", \"Bachelor's Degree\", \"Master's Degree\", \"PhD\"]", 1);
        seedFieldIfNotExists(Role.LEARNER, "areaOfInterest", "Primary Area of Interest",
                FormFieldType.TEXT, true, "^[a-zA-Z\\s]{2,50}$", null, 2);

        // Seed for PRACTITIONER (aligning with LEARNER fields)
        seedFieldIfNotExists(Role.PRACTITIONER, "educationLevel", "Highest Education Level",
                FormFieldType.SELECT, true, null,
                "[\"High School\", \"Bachelor's Degree\", \"Master's Degree\", \"PhD\"]", 1);
        seedFieldIfNotExists(Role.PRACTITIONER, "areaOfInterest", "Primary Area of Interest",
                FormFieldType.TEXT, true, "^[a-zA-Z\\s]{2,50}$", null, 2);

        // Seed for VENTURE
        seedFieldIfNotExists(Role.VENTURE, "companyName", "Company / Startup Name",
                FormFieldType.TEXT, true, "^[a-zA-Z0-9\\s.,'-]{2,100}$", null, 1);
        seedFieldIfNotExists(Role.VENTURE, "pitchDeckUrl", "Pitch Deck URL",
                FormFieldType.URL, true, null, null, 2);
        seedFieldIfNotExists(Role.VENTURE, "fundingStage", "Current Funding Stage",
                FormFieldType.SELECT, true, null,
                "[\"Idea/Concept\", \"Pre-Seed\", \"Seed\", \"Series A\", \"Bootstrapped\"]", 3);
        seedFieldIfNotExists(Role.VENTURE, "teamSize", "Full-time Team Size",
                FormFieldType.NUMBER, false, null, null, 4);

        // Seed for MENTOR
        seedFieldIfNotExists(Role.MENTOR, "expertiseDomain", "Domain Expertise",
                FormFieldType.TEXT, true, null, null, 1);
        seedFieldIfNotExists(Role.MENTOR, "yearsOfExperience", "Years of Professional Experience",
                FormFieldType.NUMBER, true, "^[0-9]{1,2}$", null, 2);
        seedFieldIfNotExists(Role.MENTOR, "linkedinProfile", "LinkedIn Profile URL",
                FormFieldType.URL, true, null, null, 3);

        // Seed for INVESTOR
        seedFieldIfNotExists(Role.INVESTOR, "investmentFirm", "Investment Firm / Angel Group",
                FormFieldType.TEXT, true, null, null, 1);
        seedFieldIfNotExists(Role.INVESTOR, "typicalCheckSize", "Typical Check Size (USD)",
                FormFieldType.NUMBER, true, null, null, 2);
        seedFieldIfNotExists(Role.INVESTOR, "preferredIndustries", "Preferred Investment Industries",
                FormFieldType.TEXT, false, null, null, 3);
    }

    private void seedEmailTemplates() {
        // English Template for Verification
        if (!emailTemplateRepository.existsByTemplateKeyAndLanguageCode("EMAIL_VERIFICATION", "en")) {
            EmailTemplate enTemplate = new EmailTemplate(
                    "EMAIL_VERIFICATION",
                    "en",
                    "Verify Your Email - Virtual Incubator System",
                    "Hello {{name}},\n\nWelcome to the Virtual Incubator System! Please click the link below to verify your email address:\n\n{{verification_link}}\n\nThis link will expire in 24 hours.\n\nBest regards,\nVIS Team"
            );
            emailTemplateRepository.save(enTemplate);
            log.info("Seeded English email template for EMAIL_VERIFICATION");
        }

        // Arabic Template for Verification
        if (!emailTemplateRepository.existsByTemplateKeyAndLanguageCode("EMAIL_VERIFICATION", "ar")) {
            EmailTemplate arTemplate = new EmailTemplate(
                    "EMAIL_VERIFICATION",
                    "ar",
                    "تأكيد بريدك الإلكتروني - نظام الحاضنة الافتراضية",
                    "مرحباً {{name}}،\n\nأهلاً بك في نظام الحاضنة الافتراضية! يرجى النقر على الرابط أدناه لتأكيد بريدك الإلكتروني:\n\n{{verification_link}}\n\nتنتهي صلاحية هذا الرابط خلال 24 ساعة.\n\nمع أطيب التحيات،\nفريق الحاضنة الافتراضية"
            );
            emailTemplateRepository.save(arTemplate);
            log.info("Seeded Arabic email template for EMAIL_VERIFICATION");
        }

        // English Template for Password Reset
        if (!emailTemplateRepository.existsByTemplateKeyAndLanguageCode("PASSWORD_RESET", "en")) {
            EmailTemplate enReset = new EmailTemplate(
                    "PASSWORD_RESET",
                    "en",
                    "Password Reset Request - Virtual Incubator System",
                    "Hello {{name}},\n\nWe received a request to reset your password for your Virtual Incubator account.\n\nPlease click the link below to set a new password:\n\n{{reset_link}}\n\nThis link will expire in 24 hours. If you did not request this, please disregard this email.\n\nBest regards,\nVIS Team"
            );
            emailTemplateRepository.save(enReset);
            log.info("Seeded English email template for PASSWORD_RESET");
        }

        // Arabic Template for Password Reset
        if (!emailTemplateRepository.existsByTemplateKeyAndLanguageCode("PASSWORD_RESET", "ar")) {
            EmailTemplate arReset = new EmailTemplate(
                    "PASSWORD_RESET",
                    "ar",
                    "إعادة تعيين كلمة المرور - نظام الحاضنة الافتراضية",
                    "مرحباً {{name}}،\n\nتلقينا طلباً لإعادة تعيين كلمة المرور الخاصة بحسابك في نظام الحاضنة الافتراضية.\n\nيرجى النقر على الرابط التالي لتعيين كلمة مرور جديدة:\n\n{{reset_link}}\n\nتنتهي صلاحية هذا الرابط خلال 24 ساعة. إذا لم تقم بهذا الطلب، يمكنك تجاهل هذه الرسالة بأمان.\n\nمع أطيب التحيات،\nفريق الحاضنة الافتراضية"
            );
            emailTemplateRepository.save(arReset);
            log.info("Seeded Arabic email template for PASSWORD_RESET");
        }

        // English Template for Venture Employee Invitation
        if (!emailTemplateRepository.existsByTemplateKeyAndLanguageCode("VENTURE_EMPLOYEE_INVITATION", "en")) {
            EmailTemplate enInvite = new EmailTemplate(
                    "VENTURE_EMPLOYEE_INVITATION",
                    "en",
                    "Invitation to Join {{venture_name}} - Virtual Incubator System",
                    "Hello,\n\n{{venture_name}} has invited you to join their startup team as {{job_title}} on the Virtual Incubator System.\n\nPlease click the link below to accept your invitation and activate your team account:\n\n{{invitation_link}}\n\nThis invitation link is valid for 7 days.\n\nBest regards,\nVIS Team"
            );
            emailTemplateRepository.save(enInvite);
            log.info("Seeded English email template for VENTURE_EMPLOYEE_INVITATION");
        }

        // Arabic Template for Venture Employee Invitation
        if (!emailTemplateRepository.existsByTemplateKeyAndLanguageCode("VENTURE_EMPLOYEE_INVITATION", "ar")) {
            EmailTemplate arInvite = new EmailTemplate(
                    "VENTURE_EMPLOYEE_INVITATION",
                    "ar",
                    "دعوة للانضمام إلى فريق {{venture_name}} - نظام الحاضنة الافتراضية",
                    "مرحباً،\n\nقام فريق {{venture_name}} بدعوتك للانضمام كـ {{job_title}} في نظام الحاضنة الافتراضية.\n\nيرجى النقر على الرابط التالي لقبول الدعوة وتفعيل حسابك:\n\n{{invitation_link}}\n\nهذا الرابط صالح لمدة 7 أيام.\n\nمع أطيب التحيات،\nفريق الحاضنة الافتراضية"
            );
            emailTemplateRepository.save(arInvite);
            log.info("Seeded Arabic email template for VENTURE_EMPLOYEE_INVITATION");
        }
    }

    private void seedFieldIfNotExists(Role role, String key, String label, FormFieldType type,
                                      boolean required, String regex, String optionsJson, int order) {
        if (!formFieldConfigRepository.existsByTargetRoleAndFieldKey(role, key)) {
            RoleFormFieldConfig config = new RoleFormFieldConfig(
                    role, key, label, type, required, regex, optionsJson, order, true
            );
            formFieldConfigRepository.save(config);
            log.info("Seeded dynamic field config: {} for role {}", key, role);
        }
    }
}
