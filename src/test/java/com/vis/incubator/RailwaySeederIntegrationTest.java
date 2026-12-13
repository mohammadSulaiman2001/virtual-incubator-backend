package com.vis.incubator;

import com.vis.incubator.modules.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:railway_seed_test;DB_CLOSE_DELAY=-1;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "JWT_SECRET=404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970",
        "SEED_ADMIN_PASSWORD=admin-test-password", "SEED_MANAGER_PASSWORD=manager-test-password",
        "COURSES_DEMO_PASSWORD=tester-test-password",
        "EMAIL_VERIFICATION_BASE_URL=https://backend.example/api/auth/verify",
        "CORS_ALLOWED_ORIGINS=https://frontend.example",
        "PORT=9087"
})
@AutoConfigureMockMvc
@ActiveProfiles({"test", "railway"})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class RailwaySeederIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder encoder;
    @Autowired Environment environment;

    @Test
    void railwayDefaultsExposeBilingualCatalogAndUseConfiguredTesterCredentials() throws Exception {
        assertThat(environment.getProperty("server.port")).isEqualTo("9087");
        mvc.perform(get("/api/common/country-prefixes")).andExpect(status().isOk());
        mvc.perform(get("/api/courses"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(4));
        mvc.perform(get("/api/courses/startup-foundations-ar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.course.title").value("أساسيات تأسيس المشاريع الناشئة"))
                .andExpect(jsonPath("$.data.lessons[0].title").value("فهم مشكلة العميل"))
                .andExpect(jsonPath("$.data.content_unlocked").value(false));
        var learner = users.findByEmail("learner.courses@vis.com").orElseThrow();
        assertThat(encoder.matches("tester-test-password", learner.getPassword())).isTrue();
        assertThat(encoder.matches("CoursesDemo@123", learner.getPassword())).isFalse();
    }
}
