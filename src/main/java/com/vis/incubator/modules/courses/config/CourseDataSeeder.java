package com.vis.incubator.modules.courses.config;

import com.vis.incubator.common.security.CustomUserDetails;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vis.incubator.modules.courses.dto.CourseDtos.*;
import com.vis.incubator.modules.courses.model.VisibilityLevel;
import com.vis.incubator.modules.courses.repository.*;
import com.vis.incubator.modules.courses.service.CourseService;
import com.vis.incubator.modules.staff.model.*;
import com.vis.incubator.modules.staff.repository.StaffUserRepository;
import com.vis.incubator.modules.user.model.*;
import com.vis.incubator.modules.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/** Explicit opt-in only: never creates demo credentials during a normal production startup. */
@Component
@Order(30)
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.courses.seed-demo", havingValue = "true")
public class CourseDataSeeder implements CommandLineRunner {
    private final UserRepository users;
    private final StaffUserRepository staff;
    private final CourseRepository courses;
    private final CourseService service;
    private final PasswordEncoder encoder;
    private final ObjectMapper objectMapper;
    @Value("${app.courses.video.bucket:}")
    private String bucket;
    @Value("${app.courses.video.prefix:courses/}")
    private String videoPrefix;
    @Value("${app.courses.demo-password:CoursesDemo@123}")
    private String demoPassword;
    @Value("${app.seed.manager-password:Manager@123}")
    private String managerPassword;

    @Override
    @Transactional
    public void run(String... args) {
        StaffUser manager = staff.findByEmail("manager@vis.com").orElseGet(() -> staff.save(new StaffUser(
                "manager@vis.com", encoder.encode(requiredPassword(managerPassword)), "Operations", "Manager", null,
                StaffRole.MANAGER, StaffStatus.ACTIVE)));
        User mentor = user("mentor.courses@vis.com", Role.MENTOR);
        User venture = user("venture.courses@vis.com", Role.VENTURE);
        User learner = user("learner.courses@vis.com", Role.LEARNER);
        CustomUserDetails managerActor = new CustomUserDetails(manager);
        CustomUserDetails mentorActor = new CustomUserDetails(mentor);
        for (String language : List.of("en", "ar")) {
            for (SeedCourse seed : readCatalog(language)) {
                // Preserve edited content, publication choices, and revoked permissions on restarts.
                if (courses.existsBySlug(seed.slug())) continue;
                CustomUserDetails owner = seed.visibility() == VisibilityLevel.PUBLIC ? managerActor : mentorActor;
                Long courseId = seed(seed, owner);
                if (seed.visibility() == VisibilityLevel.RESTRICTED) {
                    service.setMentorship(mentor.getId(), venture.getId(), true, managerActor);
                    service.assign(courseId, venture.getId(), mentorActor);
                    service.assign(courseId, learner.getId(), mentorActor);
                }
            }
        }
    }

    private User user(String email, Role role) {
        return users.findByEmail(email).orElseGet(() -> {
            User user = new User(email, encoder.encode(requiredPassword(demoPassword)), "Courses", role.name(), null, role, AccountStatus.ACTIVE);
            user.setEmailVerified(true);
            return users.save(user);
        });
    }

    private List<SeedCourse> readCatalog(String language) {
        try (InputStream input = new ClassPathResource("seed/courses-" + language + ".json").getInputStream()) {
            return objectMapper.readValue(input, objectMapper.getTypeFactory().constructCollectionType(List.class, SeedCourse.class));
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot read the " + language + " course seed catalog", ex);
        }
    }

    private Long seed(SeedCourse seed, CustomUserDetails actor) {
        List<WriteLesson> content = java.util.stream.IntStream.range(0, seed.lessons().size())
                .mapToObj(index -> new WriteLesson(seed.lessons().get(index).title(), index + 1,
                        "s3://" + (bucket.isBlank() ? "vis-course-demo" : bucket) + "/" + videoPrefix
                                + seed.slug() + "/lesson-" + (index + 1) + ".mp4",
                        seed.lessons().get(index).durationMinutes())).toList();
        return service.create(new WriteCourse(seed.title(), seed.slug(), seed.description(), seed.instructorName(),
                null, seed.category(), true, seed.price().signum() > 0, seed.price(), "USD", seed.visibility(), content), actor).id();
    }

    private String requiredPassword(String password) {
        if (password == null || password.isBlank()) {
            throw new IllegalStateException("Set COURSES_DEMO_PASSWORD and SEED_MANAGER_PASSWORD before creating demo accounts");
        }
        return password;
    }

    public record SeedCourse(String slug, String title, String description, String instructorName,
                             String category, VisibilityLevel visibility, BigDecimal price, List<SeedLesson> lessons) { }
    public record SeedLesson(String title, int durationMinutes) { }
}
