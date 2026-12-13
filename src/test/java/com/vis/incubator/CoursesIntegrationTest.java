package com.vis.incubator;

import com.fasterxml.jackson.databind.*;
import com.vis.incubator.common.security.*;
import com.vis.incubator.modules.courses.dto.CourseDtos.*;
import com.vis.incubator.modules.courses.model.*;
import com.vis.incubator.modules.courses.repository.*;
import com.vis.incubator.modules.courses.service.*;
import com.vis.incubator.modules.staff.model.*;
import com.vis.incubator.modules.staff.repository.StaffUserRepository;
import com.vis.incubator.modules.user.model.*;
import com.vis.incubator.modules.user.repository.UserRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CoursesIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired CourseService service;
    @Autowired CourseRepository courses;
    @Autowired CourseLessonRepository lessons;
    @Autowired CourseEnrollmentRepository enrollments;
    @Autowired CourseAccessPermissionRepository permissions;
    @Autowired LessonProgressRepository progress;
    @Autowired UserRepository users;
    @Autowired StaffUserRepository staff;
    @Autowired JwtService jwt;
    @SpyBean CourseVideoService videos;
    CustomUserDetails admin, manager, mentor, otherMentor, learner, otherLearner, venture, investor;

    @BeforeEach
    void setup() {
        admin = new CustomUserDetails(staff.findByEmail("admin@vis.com").orElseThrow());
        manager = new CustomUserDetails(staff.findByEmail("manager@vis.com").orElseThrow());
        mentor = user(Role.MENTOR);
        otherMentor = user(Role.MENTOR);
        learner = user(Role.LEARNER);
        otherLearner = user(Role.LEARNER);
        venture = user(Role.VENTURE);
        investor = user(Role.INVESTOR);
        doReturn("https://private.example/video?temporary-signature=test").when(videos).playbackUrl(anyString());
    }

    @Test
    void discoveryFiltersBeforePaginationAndDoesNotLeakDraftsOrOtherPrivateCourses() throws Exception {
        CourseView open = create(VisibilityLevel.PUBLIC, false, admin);
        CourseView restricted = create(VisibilityLevel.RESTRICTED, false, mentor);
        CourseView privateCourse = create(VisibilityLevel.PRIVATE, false, mentor);
        CourseView draft = create(VisibilityLevel.PUBLIC, false, admin);
        courses.findById(draft.id()).orElseThrow().setPublished(false);
        service.assign(restricted.id(), learner.getId(), mentor);
        service.assign(privateCourse.id(), learner.getId(), manager);

        mvc.perform(get("/api/courses?category=testing&size=1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].id").value(open.id()));
        mvc.perform(as(get("/api/v1/courses?category=testing&size=1"), learner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(3))
                .andExpect(jsonPath("$.data.content", hasSize(1)));
        mvc.perform(as(get("/api/courses?category=testing"), otherLearner))
                .andExpect(jsonPath("$.data.totalElements").value(1));
        mvc.perform(as(get("/api/courses?category=testing"), admin))
                .andExpect(jsonPath("$.data.totalElements").value(4));
        mvc.perform(as(get("/api/courses?category=testing"), otherMentor))
                .andExpect(jsonPath("$.data.totalElements").value(1));
        mvc.perform(get("/api/courses/" + privateCourse.slug())).andExpect(status().isNotFound());
        mvc.perform(as(get("/api/courses/" + draft.slug()), learner)).andExpect(status().isNotFound());
        verify(videos, never()).playbackUrl(anyString());
    }

    @Test
    void publicMetadataDoesNotExposeVideosUntilEnrollmentAndProgressUsesAllLessons() throws Exception {
        CourseView course = create(VisibilityLevel.PUBLIC, false, admin);
        List<CourseLesson> content = lessons.findByCourseIdOrderBySequenceOrderAsc(course.id());
        mvc.perform(get("/api/courses/" + course.slug())).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.data.content_unlocked").value(false))
                .andExpect(jsonPath("$.data.lessons[0].video_url").isEmpty());
        mvc.perform(as(patch("/api/courses/lessons/" + content.get(0).getId() + "/progress"), learner)
                .contentType(MediaType.APPLICATION_JSON).content("{\"completion_percentage\":100}"))
                .andExpect(status().isForbidden());
        JsonNode first = data(mvc.perform(as(post("/api/courses/" + course.id() + "/enroll"), learner)).andExpect(status().isOk()));
        mvc.perform(as(post("/api/courses/" + course.id() + "/enroll"), learner))
                .andExpect(jsonPath("$.data.id").value(first.get("id").asLong()))
                .andExpect(jsonPath("$.data.payment_status").value("FREE"));
        mvc.perform(as(get("/api/courses/" + course.slug()), learner))
                .andExpect(jsonPath("$.data.content_unlocked").value(true))
                .andExpect(jsonPath("$.data.lessons[0].video_url", containsString("temporary-signature")));
        update(content.get(0).getId(), 100, learner).andExpect(jsonPath("$.data.enrollment.progress_percentage").value(50));
        update(content.get(0).getId(), 100, learner).andExpect(jsonPath("$.data.enrollment.progress_percentage").value(50));
        update(content.get(1).getId(), 100, learner).andExpect(jsonPath("$.data.enrollment.completed").value(true));
        update(content.get(1).getId(), 50, learner).andExpect(jsonPath("$.data.enrollment.progress_percentage").value(75))
                .andExpect(jsonPath("$.data.enrollment.completed").value(false));
        assertThat(progress.count()).isEqualTo(2);
        service.addLesson(course.id(), new WriteLesson("New lesson", 3, "s3://test/courses/third.mp4", 5), admin);
        assertThat(enrollments.findByCourseIdAndUserId(course.id(), learner.getId()).orElseThrow().getProgressPercentage()).isEqualTo(50);
    }

    @Test
    void pendingPaymentCannotUnlockVideosOrProgressAndPaidStatusCannotBeSetByClient() throws Exception {
        CourseView course = create(VisibilityLevel.PUBLIC, true, admin);
        mvc.perform(as(post("/api/courses/" + course.id() + "/enroll"), learner)
                .contentType(MediaType.APPLICATION_JSON).content("{\"payment_status\":\"PAID\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.payment_status").value("PENDING_PAYMENT"));
        mvc.perform(as(get("/api/courses/" + course.slug()), learner))
                .andExpect(jsonPath("$.data.content_unlocked").value(false))
                .andExpect(jsonPath("$.data.lessons[0].video_url").isEmpty());
        Long lessonId = lessons.findByCourseIdOrderBySequenceOrderAsc(course.id()).get(0).getId();
        mvc.perform(as(patch("/api/courses/lessons/" + lessonId + "/progress"), learner)
                .contentType(MediaType.APPLICATION_JSON).content("{\"completion_percentage\":100}"))
                .andExpect(status().isPaymentRequired());
        verify(videos, never()).playbackUrl(anyString());
        CourseEnrollment enrollment = enrollments.findByCourseIdAndUserId(course.id(), learner.getId()).orElseThrow();
        // Simulate a future trusted payment integration, never a public HTTP mutation.
        enrollment.setPaymentStatus(PaymentStatus.PAID);
        mvc.perform(as(get("/api/courses/" + course.slug()), learner))
                .andExpect(jsonPath("$.data.content_unlocked").value(true));
        update(lessonId, 100, learner).andExpect(status().isOk());
    }

    @Test
    void mentorsOnlyManageOwnedCoursesAndMentoredVenturesWhileStaffCanOverride() throws Exception {
        CourseView course = create(VisibilityLevel.PRIVATE, false, mentor);
        mvc.perform(as(post("/api/courses/" + course.id() + "/assign"), otherMentor)
                .contentType(MediaType.APPLICATION_JSON).content(target(learner))).andExpect(status().isForbidden());
        mvc.perform(as(post("/api/courses/" + course.id() + "/assign"), mentor)
                .contentType(MediaType.APPLICATION_JSON).content(target(venture))).andExpect(status().isForbidden());
        mvc.perform(as(put("/api/admin-or-mentor/courses/mentors/" + mentor.getId() + "/ventures/" + venture.getId()), mentor))
                .andExpect(status().isForbidden());
        mvc.perform(as(put("/api/admin-or-mentor/courses/mentors/" + mentor.getId() + "/ventures/" + venture.getId()), manager))
                .andExpect(status().isOk());
        mvc.perform(as(post("/api/courses/" + course.id() + "/assign"), mentor)
                .contentType(MediaType.APPLICATION_JSON).content(target(venture)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.assigned_by_realm").value("ECOSYSTEM"));
        mvc.perform(as(post("/api/admin-or-mentor/courses/" + course.id() + "/permissions"), manager)
                .contentType(MediaType.APPLICATION_JSON).content(target(venture)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.assigned_by_realm").value("STAFF"));
        assertThat(permissions.count()).isEqualTo(1);
        mvc.perform(as(post("/api/courses/" + course.id() + "/assign"), mentor)
                .contentType(MediaType.APPLICATION_JSON).content(target(learner))).andExpect(status().isOk());
        mvc.perform(as(post("/api/courses/" + course.id() + "/assign"), manager)
                .contentType(MediaType.APPLICATION_JSON).content(target(investor))).andExpect(status().isBadRequest());
        assertThat(course.createdByRealm()).isEqualTo("ECOSYSTEM");
    }

    @Test
    void revokingAssignmentInvalidatesExistingEnrollmentForDetailsAndProgress() throws Exception {
        CourseView course = create(VisibilityLevel.RESTRICTED, false, mentor);
        service.assign(course.id(), learner.getId(), mentor);
        service.enroll(course.id(), learner);
        mvc.perform(as(delete("/api/admin-or-mentor/courses/" + course.id() + "/permissions/" + learner.getId()), admin))
                .andExpect(status().isOk());
        mvc.perform(as(get("/api/courses/" + course.slug()), learner)).andExpect(status().isNotFound());
        mvc.perform(as(post("/api/courses/" + course.id() + "/enroll"), learner)).andExpect(status().isNotFound());
        Long lessonId = lessons.findByCourseIdOrderBySequenceOrderAsc(course.id()).get(0).getId();
        mvc.perform(as(patch("/api/courses/lessons/" + lessonId + "/progress"), learner)
                .contentType(MediaType.APPLICATION_JSON).content("{\"completion_percentage\":100}"))
                .andExpect(status().isNotFound());
        assertThat(enrollments.count()).isEqualTo(1);
        assertThat(progress.count()).isZero();
    }

    @Test
    void creationValidationAndAuthenticationBarriers() throws Exception {
        String body = mapper.writeValueAsString(request(VisibilityLevel.PUBLIC, false));
        mvc.perform(post("/api/admin-or-mentor/courses").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        mvc.perform(as(post("/api/admin-or-mentor/courses"), learner).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        mvc.perform(as(post("/api/admin-or-mentor/courses"), mentor).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        mvc.perform(as(post("/api/admin-or-mentor/courses"), admin).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.created_by_realm").value("STAFF"));
        mvc.perform(as(post("/api/admin-or-mentor/courses"), admin).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
        for (String invalid : List.of(body.replace("PUBLIC", "UNKNOWN"), body.replace("\"is_paid\":false", "\"is_paid\":true"),
                body.replace("s3://test/courses/one.mp4", "https://public.example/video.mp4"))) {
            // Fresh slug avoids the duplicate slug guard for otherwise-invalid video input.
            var json = (com.fasterxml.jackson.databind.node.ObjectNode) mapper.readTree(invalid);
            json.put("slug", "invalid-" + UUID.randomUUID());
            mvc.perform(as(post("/api/admin-or-mentor/courses"), admin)
                    .contentType(MediaType.APPLICATION_JSON).content(json.toString())).andExpect(status().isBadRequest());
        }
        mvc.perform(get("/api/courses?size=101")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/courses?page=oops")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/courses/123/enroll")).andExpect(status().isUnauthorized());
    }

    @Test
    void invalidProgressAndDeactivatedAccountsAreRejected() throws Exception {
        CourseView course = create(VisibilityLevel.PUBLIC, false, admin);
        service.enroll(course.id(), learner);
        Long lessonId = lessons.findByCourseIdOrderBySequenceOrderAsc(course.id()).get(0).getId();
        for (String value : List.of("-1", "101", "null")) {
            mvc.perform(as(patch("/api/courses/lessons/" + lessonId + "/progress"), learner)
                    .contentType(MediaType.APPLICATION_JSON).content("{\"completion_percentage\":" + value + "}"))
                    .andExpect(status().isBadRequest());
        }
        users.findById(learner.getId()).orElseThrow().setStatus(AccountStatus.DEACTIVATED);
        mvc.perform(as(get("/api/courses/" + course.slug()), learner)).andExpect(status().isForbidden());
        mvc.perform(as(post("/api/courses/" + course.id() + "/enroll"), learner)).andExpect(status().isForbidden());
    }

    @Test
    void staffAndEcosystemIdCollisionDoesNotGrantMentorOwnership() throws Exception {
        StaffUser collision = staff.saveAndFlush(new StaffUser(UUID.randomUUID() + "@test.com", "unused", "Staff", "Test",
                null, StaffRole.MANAGER, StaffStatus.ACTIVE));
        while (!collision.getId().equals(mentor.getId())) {
            if (collision.getId() < mentor.getId()) {
                collision = staff.saveAndFlush(new StaffUser(UUID.randomUUID() + "@test.com", "unused", "Staff", "Test",
                        null, StaffRole.MANAGER, StaffStatus.ACTIVE));
            } else {
                mentor = user(Role.MENTOR);
            }
        }
        assertThat(collision.getId()).isEqualTo(mentor.getId());
        CourseView course = create(VisibilityLevel.PRIVATE, false, new CustomUserDetails(collision));
        mvc.perform(as(get("/api/courses/" + course.slug()), mentor)).andExpect(status().isNotFound());
        mvc.perform(as(post("/api/courses/" + course.id() + "/assign"), mentor)
                .contentType(MediaType.APPLICATION_JSON).content(target(learner))).andExpect(status().isForbidden());
    }

    private CustomUserDetails user(Role role) {
        return new CustomUserDetails(users.saveAndFlush(new User(UUID.randomUUID() + "@test.com", "unused", "Test", "User", null, role, AccountStatus.ACTIVE)));
    }
    private WriteCourse request(VisibilityLevel visibility, boolean paid) {
        return new WriteCourse("Test course", "test-" + UUID.randomUUID(), "Description", "Mentor", null, "Testing", true,
                paid, paid ? new BigDecimal("49.99") : BigDecimal.ZERO, "USD", visibility,
                List.of(new WriteLesson("One", 1, "s3://test/courses/one.mp4", 10), new WriteLesson("Two", 2, "s3://test/courses/two.mp4", 20)));
    }
    private CourseView create(VisibilityLevel visibility, boolean paid, CustomUserDetails actor) {
        return service.create(request(visibility, paid), actor);
    }
    private MockHttpServletRequestBuilder as(MockHttpServletRequestBuilder request, CustomUserDetails actor) {
        return request.header("Authorization", "Bearer " + jwt.generateToken(actor, Map.of("realm", actor.getRealm())));
    }
    private String target(CustomUserDetails actor) { return "{\"target_user_id\":" + actor.getId() + "}"; }
    private JsonNode data(ResultActions result) throws Exception {
        return mapper.readTree(result.andReturn().getResponse().getContentAsString()).get("data");
    }
    private ResultActions update(Long id, int percentage, CustomUserDetails actor) throws Exception {
        return mvc.perform(as(patch("/api/courses/lessons/" + id + "/progress"), actor)
                .contentType(MediaType.APPLICATION_JSON).content("{\"completion_percentage\":" + percentage + "}"))
                .andExpect(status().isOk());
    }
}
