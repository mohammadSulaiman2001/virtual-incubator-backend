package com.vis.incubator.modules.auth.service;

import com.vis.incubator.common.config.MailConfig;
import com.vis.incubator.modules.cms.model.EmailTemplate;
import com.vis.incubator.modules.cms.repository.EmailTemplateRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    public static final String TEMPLATE_EMAIL_VERIFICATION = "EMAIL_VERIFICATION";
    public static final String TEMPLATE_PASSWORD_RESET = "PASSWORD_RESET";
    public static final String TEMPLATE_VENTURE_EMPLOYEE_INVITATION = "VENTURE_EMPLOYEE_INVITATION";

    private final JavaMailSender mailSender;
    private final MailConfig mailConfig;
    private final EmailTemplateRepository emailTemplateRepository;

    public EmailService(JavaMailSender mailSender,
                        MailConfig mailConfig,
                        EmailTemplateRepository emailTemplateRepository) {
        this.mailSender = mailSender;
        this.mailConfig = mailConfig;
        this.emailTemplateRepository = emailTemplateRepository;
    }

    public void sendVerificationEmail(String recipientEmail, String recipientName, String token, String languageCode) {
        String lang = resolveLanguage(languageCode);
        String baseUrl = mailConfig.getVerificationBaseUrl();
        // Point to /api/auth/verify or the configured base url
        String verificationEndpoint = baseUrl.contains("/verify-email")
                ? baseUrl.replace("/verify-email", "/verify")
                : baseUrl;
        String verificationUrl = verificationEndpoint + "?token=" + token;

        // Clear console log for development, testing, and debugging
        log.info("=========================================================================================");
        log.info("[EMAIL VERIFICATION TOKEN] For recipient '{}': {}", recipientEmail, token);
        log.info("[EMAIL VERIFICATION LANGUAGE] {}", lang);
        log.info("[EMAIL VERIFICATION LINK] {}", verificationUrl);
        log.info("=========================================================================================");

        // Fetch template from database with fallback
        String name = (recipientName != null && !recipientName.isBlank()) ? recipientName.trim() : "User";
        String subject;
        String body;

        Optional<EmailTemplate> templateOpt = emailTemplateRepository
                .findByTemplateKeyAndLanguageCode(TEMPLATE_EMAIL_VERIFICATION, lang)
                .or(() -> emailTemplateRepository.findByTemplateKeyAndLanguageCode(TEMPLATE_EMAIL_VERIFICATION, "en"));

        if (templateOpt.isPresent()) {
            EmailTemplate template = templateOpt.get();
            subject = template.getSubject();
            body = template.getBodyContent()
                    .replace("{{name}}", name)
                    .replace("{{verification_link}}", verificationUrl)
                    .replace("{{verificationLink}}", verificationUrl);
        } else {
            // Default fallback if DB has not yet been seeded
            if ("ar".equalsIgnoreCase(lang)) {
                subject = "تأكيد بريدك الإلكتروني - نظام الحاضنة الافتراضية";
                body = "مرحباً " + name + "،\n\nأهلاً بك في نظام الحاضنة الافتراضية! يرجى النقر على الرابط أدناه لتأكيد بريدك الإلكتروني:\n\n"
                        + verificationUrl + "\n\nتنتهي صلاحية هذا الرابط خلال " + mailConfig.getTokenExpirationHours() + " ساعة.";
            } else {
                subject = "Virtual Incubator System - Verify Your Email";
                body = "Welcome " + name + "!\n\nPlease verify your email address by clicking the link below:\n\n"
                        + verificationUrl + "\n\nThis link will expire in " + mailConfig.getTokenExpirationHours() + " hours.";
            }
        }

        dispatchEmail(recipientEmail, subject, body, lang, "Verification");
    }

    public void sendVerificationEmail(String recipientEmail, String token) {
        sendVerificationEmail(recipientEmail, null, token, "en");
    }

    public void sendPasswordResetEmail(String recipientEmail, String recipientName, String token, String languageCode) {
        String lang = resolveLanguage(languageCode);
        String baseUrl = mailConfig.getVerificationBaseUrl();
        String resetEndpoint = baseUrl.replaceAll("/api/(v1/)?auth/(verify-email|verify)", "/api/auth/reset-password");
        if (!resetEndpoint.contains("/api/auth/reset-password")) {
            resetEndpoint = "http://localhost:8080/api/auth/reset-password";
        }
        String resetUrl = resetEndpoint + "?token=" + token;

        log.info("=========================================================================================");
        log.info("[PASSWORD RESET TOKEN] For recipient '{}': {}", recipientEmail, token);
        log.info("[PASSWORD RESET LANGUAGE] {}", lang);
        log.info("[PASSWORD RESET LINK] {}", resetUrl);
        log.info("=========================================================================================");

        String name = (recipientName != null && !recipientName.isBlank()) ? recipientName.trim() : "User";
        String subject;
        String body;

        Optional<EmailTemplate> templateOpt = emailTemplateRepository
                .findByTemplateKeyAndLanguageCode(TEMPLATE_PASSWORD_RESET, lang)
                .or(() -> emailTemplateRepository.findByTemplateKeyAndLanguageCode(TEMPLATE_PASSWORD_RESET, "en"));

        if (templateOpt.isPresent()) {
            EmailTemplate template = templateOpt.get();
            subject = template.getSubject();
            body = template.getBodyContent()
                    .replace("{{name}}", name)
                    .replace("{{reset_link}}", resetUrl)
                    .replace("{{resetLink}}", resetUrl);
        } else {
            if ("ar".equalsIgnoreCase(lang)) {
                subject = "إعادة تعيين كلمة المرور - نظام الحاضنة الافتراضية";
                body = "مرحباً " + name + "،\n\nتلقينا طلباً لإعادة تعيين كلمة المرور الخاصة بحسابك في الحاضنة الافتراضية. يرجى النقر على الرابط التالي:\n\n"
                        + resetUrl + "\n\nتنتهي صلاحية هذا الرابط خلال 24 ساعة. إذا لم تطلب ذلك، يمكنك تجاهل هذا البريد بأمان.";
            } else {
                subject = "Password Reset Request - Virtual Incubator System";
                body = "Hello " + name + ",\n\nWe received a request to reset your password. Click the link below to set a new password:\n\n"
                        + resetUrl + "\n\nThis link will expire in 24 hours. If you did not make this request, please ignore this email.";
            }
        }

        dispatchEmail(recipientEmail, subject, body, lang, "Password Reset");
    }

    public void sendEmployeeInvitationEmail(String recipientEmail, String ventureName, String jobTitle, String token, String languageCode) {
        String lang = resolveLanguage(languageCode);
        String baseUrl = mailConfig.getVerificationBaseUrl();
        String inviteEndpoint = baseUrl.replaceAll("/api/(v1/)?auth/(verify-email|verify)", "/api/auth/invitation/accept");
        if (!inviteEndpoint.contains("/api/auth/invitation/accept")) {
            inviteEndpoint = "http://localhost:8080/api/auth/invitation/accept";
        }
        String inviteUrl = inviteEndpoint + "?token=" + token;

        log.info("=========================================================================================");
        log.info("[VENTURE EMPLOYEE INVITATION] For recipient '{}': {}", recipientEmail, token);
        log.info("[VENTURE EMPLOYEE LANGUAGE] {}", lang);
        log.info("[VENTURE EMPLOYEE LINK] {}", inviteUrl);
        log.info("=========================================================================================");

        String vName = (ventureName != null && !ventureName.isBlank()) ? ventureName.trim() : "Venture";
        String jTitle = (jobTitle != null && !jobTitle.isBlank()) ? jobTitle.trim() : "Team Member";
        String subject;
        String body;

        Optional<EmailTemplate> templateOpt = emailTemplateRepository
                .findByTemplateKeyAndLanguageCode(TEMPLATE_VENTURE_EMPLOYEE_INVITATION, lang)
                .or(() -> emailTemplateRepository.findByTemplateKeyAndLanguageCode(TEMPLATE_VENTURE_EMPLOYEE_INVITATION, "en"));

        if (templateOpt.isPresent()) {
            EmailTemplate template = templateOpt.get();
            subject = template.getSubject().replace("{{venture_name}}", vName);
            body = template.getBodyContent()
                    .replace("{{venture_name}}", vName)
                    .replace("{{job_title}}", jTitle)
                    .replace("{{invitation_link}}", inviteUrl)
                    .replace("{{invitationLink}}", inviteUrl);
        } else {
            if ("ar".equalsIgnoreCase(lang)) {
                subject = "دعوة للانضمام إلى فريق " + vName + " - نظام الحاضنة الافتراضية";
                body = "مرحباً،\n\nقام فريق " + vName + " بدعوتك للانضمام إلى فريق العمل كـ " + jTitle + " في نظام الحاضنة الافتراضية.\n\n"
                        + "يرجى النقر على الرابط التالي لقبول الدعوة وتفعيل حسابك:\n\n"
                        + inviteUrl + "\n\nهذه الدعوة صالحة لمدة 7 أيام.\n\nمع أطيب التحيات،\nفريق الحاضنة الافتراضية";
            } else {
                subject = "Invitation to Join " + vName + " - Virtual Incubator System";
                body = "Hello,\n\n" + vName + " has invited you to join their team as " + jTitle + " on the Virtual Incubator System.\n\n"
                        + "Please click the link below to accept your invitation and complete your profile:\n\n"
                        + inviteUrl + "\n\nThis invitation link will expire in 7 days.\n\nBest regards,\nVIS Team";
            }
        }

        dispatchEmail(recipientEmail, subject, body, lang, "Employee Invitation");
    }

    public void sendOtpEmail(String recipientEmail, String recipientName, String otpCode, String languageCode) {
        String lang = resolveLanguage(languageCode);
        String name = (recipientName != null && !recipientName.isBlank()) ? recipientName.trim() : "User";
        String subject;
        String body;

        if ("ar".equalsIgnoreCase(lang)) {
            subject = "رمز التحقق الخاص بك - نظام الحاضنة الافتراضية";
            body = "مرحباً " + name + "،\n\nرمز التحقق الخاص بك هو: " + otpCode + "\n\nصالح لمدة 10 دقائق. يرجى عدم مشاركة هذا الرمز مع أي شخص.\n\nمع تحيات فريق الحاضنة الافتراضية";
        } else {
            subject = "Your Verification Code - Virtual Incubator System";
            body = "Hello " + name + ",\n\nYour verification code is: " + otpCode + "\n\nThis code will expire in 10 minutes. Please do not share it with anyone.\n\nBest regards,\nVirtual Incubator Team";
        }

        log.info("=========================================================================================");
        log.info("[EMAIL OTP CODE] For recipient '{}': {}", recipientEmail, otpCode);
        log.info("[EMAIL OTP LANGUAGE] {}", lang);
        log.info("=========================================================================================");

        dispatchEmail(recipientEmail, subject, body, lang, "OTP Verification");
    }

    private void dispatchEmail(String recipientEmail, String subject, String body, String lang, String type) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(mailConfig.getFromAddress());
            message.setTo(recipientEmail);
            message.setSubject(subject);
            message.setText(body);

            mailSender.send(message);
            log.info("{} email successfully dispatched via SMTP to {} (lang: {})", type, recipientEmail, lang);
        } catch (Exception ex) {
            log.warn("Could not dispatch {} email via SMTP (SMTP server might be offline): {}", type, ex.getMessage());
        }
    }

    public String resolveLanguage(String acceptLanguage) {
        if (acceptLanguage == null || acceptLanguage.isBlank()) {
            return "en";
        }
        String lower = acceptLanguage.toLowerCase().trim();
        if (lower.startsWith("ar") || lower.contains("ar")) {
            return "ar";
        }
        return "en";
    }
}
