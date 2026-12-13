package com.vis.incubator;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vis.incubator.modules.auth.dto.LoginRequest;
import com.vis.incubator.modules.cms.dto.CreateRoleFormFieldRequest;
import com.vis.incubator.modules.cms.model.FormFieldType;
import com.vis.incubator.modules.user.model.Role;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.test.annotation.DirtiesContext;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
public class CmsFormFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private JavaMailSender javaMailSender;

    @Test
    @DisplayName("Admin creates a new required dynamic field for VENTURE and verifies it is publicly returned")
    void testAdminCreatesFieldAndPubliclyRetrievable() throws Exception {
        // 1. Admin login to obtain JWT via internal staff login
        LoginRequest adminLogin = new LoginRequest("admin@vis.com", "Admin@123");
        MvcResult loginResult = mockMvc.perform(post("/api/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(adminLogin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();

        JsonNode loginNode = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String adminToken = loginNode.get("data").get("token").asText();
        assertNotNull(adminToken);

        // 2. Admin creates a new dynamic field for VENTURE
        CreateRoleFormFieldRequest newFieldRequest = new CreateRoleFormFieldRequest(
                Role.VENTURE,
                "targetMarket",
                "Primary Target Market",
                FormFieldType.TEXT,
                true,
                "^[a-zA-Z\\s]{2,50}$",
                null,
                10,
                true
        );

        mockMvc.perform(post("/api/v1/cms/forms")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newFieldRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.fieldKey").value("targetMarket"))
                .andExpect(jsonPath("$.data.targetRole").value("VENTURE"))
                .andExpect(jsonPath("$.data.required").value(true));

        // 3. Public user fetches VENTURE signup form fields (unauthenticated)
        MvcResult getFieldsResult = mockMvc.perform(get("/api/v1/cms/forms/VENTURE")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data[*].fieldKey", hasItem("targetMarket")))
                .andReturn();

        String responseJson = getFieldsResult.getResponse().getContentAsString();
        assertTrue(responseJson.contains("targetMarket"));
        assertTrue(responseJson.contains("Primary Target Market"));

        // 4. Verify unauthenticated POST to /api/v1/cms/forms is blocked
        mockMvc.perform(post("/api/v1/cms/forms")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newFieldRequest)))
                .andExpect(status().isUnauthorized());
    }
}
