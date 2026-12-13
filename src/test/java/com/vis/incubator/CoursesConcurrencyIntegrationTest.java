package com.vis.incubator;

import com.vis.incubator.common.security.CustomUserDetails;
import com.vis.incubator.modules.courses.config.CourseDataSeeder;
import com.vis.incubator.modules.courses.dto.CourseDtos.*;
import com.vis.incubator.modules.courses.model.*;
import com.vis.incubator.modules.courses.repository.*;
import com.vis.incubator.modules.courses.service.CourseService;
import com.vis.incubator.modules.staff.repository.StaffUserRepository;
import com.vis.incubator.modules.user.model.*;
import com.vis.incubator.modules.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.IntConsumer;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:courses_concurrency;DB_CLOSE_DELAY=-1;MODE=MySQL;LOCK_TIMEOUT=10000",
        "app.courses.seed-demo=true"
})
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class CoursesConcurrencyIntegrationTest {
    @Autowired CourseService service;
    @Autowired CourseDataSeeder seeder;
    @Autowired CourseRepository courses;
    @Autowired CourseLessonRepository lessons;
    @Autowired CourseAccessPermissionRepository permissions;
    @Autowired CourseEnrollmentRepository enrollments;
    @Autowired UserRepository users;
    @Autowired StaffUserRepository staff;

    @Test
    void demoSeedIsIdempotentAndPrivateCourseHasNoAssignments() {
        long count = courses.count();
        long grants = permissions.count();
        long userCount = users.count();
        seeder.run();
        assertThat(courses.count()).isEqualTo(count);
        assertThat(permissions.count()).isEqualTo(grants);
        assertThat(users.count()).isEqualTo(userCount);
        var privateCourse = courses.findBySlug("mentor-private-workshop").orElseThrow();
        var learner = users.findByEmail("learner.courses@vis.com").orElseThrow();
        assertThat(permissions.existsByCourseIdAndTargetUserId(privateCourse.getId(), learner.getId())).isFalse();
        assertThat(courses.findBySlug("startup-foundations").orElseThrow().isPaid()).isFalse();
        assertThat(courses.findBySlug("startup-foundations-ar").orElseThrow().getTitle())
                .isEqualTo("أساسيات تأسيس المشاريع الناشئة");
        assertThat(lessons.findByCourseIdOrderBySequenceOrderAsc(privateCourse.getId())).hasSize(2);
        var arabicRestricted = courses.findBySlug("mentorship-growth-ar").orElseThrow();
        assertThat(permissions.existsByCourseIdAndTargetUserId(arabicRestricted.getId(), learner.getId())).isTrue();
        var visible = service.list(null, null, 0, 100).getContent();
        assertThat(visible).extracting(CourseView::slug)
                .contains("startup-foundations", "startup-foundations-ar", "investment-readiness", "investment-readiness-ar")
                .doesNotContain("mentorship-growth", "mentorship-growth-ar", "mentor-private-workshop-ar");
    }

    @Test
    void restartPreservesCourseEditsAndRevokedAssignments() {
        var manager = new CustomUserDetails(staff.findByEmail("manager@vis.com").orElseThrow());
        var learner = users.findByEmail("learner.courses@vis.com").orElseThrow();
        var restricted = courses.findBySlug("mentorship-growth").orElseThrow();
        String oldTitle = restricted.getTitle();
        service.revoke(restricted.getId(), learner.getId(), manager);
        restricted.setTitle("Staff edited title");
        courses.saveAndFlush(restricted);
        try {
            seeder.run();
            assertThat(permissions.existsByCourseIdAndTargetUserId(restricted.getId(), learner.getId())).isFalse();
            assertThat(courses.findById(restricted.getId()).orElseThrow().getTitle()).isEqualTo("Staff edited title");
        } finally {
            restricted.setTitle(oldTitle);
            courses.saveAndFlush(restricted);
            service.assign(restricted.getId(), learner.getId(), manager);
        }
    }

    @Test
    void concurrentGrantsEnrollmentsAndLessonUpdatesAreSerialized() throws Exception {
        var manager = new CustomUserDetails(staff.findByEmail("manager@vis.com").orElseThrow());
        var learner = new CustomUserDetails(users.saveAndFlush(new User(UUID.randomUUID() + "@test.com", "unused",
                "Concurrent", "Learner", null, Role.LEARNER, AccountStatus.ACTIVE)));
        CourseView course = service.create(new WriteCourse("Concurrency", "concurrency-" + UUID.randomUUID(), null,
                "VIS", null, "Testing", true, false, BigDecimal.ZERO, "USD", VisibilityLevel.RESTRICTED,
                List.of(new WriteLesson("One", 1, "s3://test/courses/one.mp4", 10),
                        new WriteLesson("Two", 2, "s3://test/courses/two.mp4", 10))), manager);
        simultaneously(6, i -> service.assign(course.id(), learner.getId(), manager));
        Set<Long> enrollmentIds = ConcurrentHashMap.newKeySet();
        simultaneously(6, i -> enrollmentIds.add(service.enroll(course.id(), learner).id()));
        assertThat(enrollmentIds).hasSize(1);
        var content = lessons.findByCourseIdOrderBySequenceOrderAsc(course.id());
        simultaneously(2, i -> service.updateProgress(content.get(i).getId(), 100, learner));
        var enrollment = enrollments.findByCourseIdAndUserId(course.id(), learner.getId()).orElseThrow();
        assertThat(enrollment.getProgressPercentage()).isEqualTo(100);
        assertThat(enrollment.isCompleted()).isTrue();
    }

    private void simultaneously(int count, IntConsumer task) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(count);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                int index = i;
                futures.add(executor.submit(() -> {
                    try { start.await(); }
                    catch (InterruptedException ex) { Thread.currentThread().interrupt(); throw new RuntimeException(ex); }
                    task.accept(index);
                }));
            }
            start.countDown();
            for (Future<?> future : futures) future.get(20, TimeUnit.SECONDS);
        } finally { executor.shutdownNow(); }
    }
}
