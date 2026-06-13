package com.example.gradecert;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class WorkflowIntegrationTest {
    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Test
    void fullCredentialWorkflow() throws Exception {
        String teacherToken = login("teacher", "teacher123");
        String registrarToken = login("registrar", "registrar123");

        long submissionId = postJson(
                "/api/grade-submissions",
                teacherToken,
                Map.of(
                        "courseOfferingId", 1,
                        "studentNo", "2023123456",
                        "studentName", "闄堜竴",
                        "rawScore", 93.5,
                        "finalGrade", "A",
                        "gradePoint", 4.0,
                        "remark", "checked"
                )
        ).at("/data/id").asLong();

        mockMvc.perform(post("/api/grade-submissions/" + submissionId + "/approve")
                        .header("Authorization", "Bearer " + registrarToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.approvalStatus").value("APPROVED"));

        JsonNode issued = postJson(
                "/api/credentials/issue",
                registrarToken,
                Map.of(
                        "submissionId", submissionId,
                        "credentialType", "COURSE_GRADE",
                        "templateCode", "GRADE_CERT_V1",
                        "shareMode", "JSON"
                )
        ).at("/data");

        String recordId = issued.get("recordId").asText();
        String credentialJson = issued.get("credentialJson").asText();
        assertThat(recordId).startsWith("0x");

        mockMvc.perform(post("/api/credentials/issue")
                        .header("Authorization", "Bearer " + registrarToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "submissionId", submissionId,
                                "credentialType", "COURSE_GRADE",
                                "templateCode", "GRADE_CERT_V1",
                                "shareMode", "JSON"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.recordId").value(recordId));

        postJsonNoAuth("/api/verify", Map.of("recordId", recordId, "credentialJson", credentialJson))
                .at("/data/valid").asBoolean();

        mockMvc.perform(post("/api/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("recordId", recordId, "credentialJson", credentialJson))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.resultCode").value("VALID"))
                .andExpect(jsonPath("$.data.chainStatus").value("ACTIVE"))
                .andExpect(jsonPath("$.data.digestMatched").value(true))
                .andExpect(jsonPath("$.data.chainAccepted").value(true))
                .andExpect(jsonPath("$.data.chainIssuer").value("mock-issuer"))
                .andExpect(jsonPath("$.data.metadataUri").value("db://credential/" + recordId))
                .andExpect(jsonPath("$.data.chainMode").value("mock"));

        ObjectNode tampered = (ObjectNode) objectMapper.readTree(credentialJson);
        tampered.put("finalGrade", "B");
        mockMvc.perform(post("/api/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "recordId", recordId,
                                "credentialJson", objectMapper.writeValueAsString(tampered)
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.valid").value(false))
                .andExpect(jsonPath("$.data.resultCode").value("MISMATCH"))
                .andExpect(jsonPath("$.data.digestMatched").value(false))
                .andExpect(jsonPath("$.data.chainAccepted").value(false))
                .andExpect(jsonPath("$.data.chainStatus").value("ACTIVE"));

        mockMvc.perform(post("/api/credentials/" + recordId + "/revoke")
                        .header("Authorization", "Bearer " + registrarToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("revokeCode", 1, "reason", "娴嬭瘯鍚婇攢"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.recordStatus").value("REVOKED"));

        mockMvc.perform(post("/api/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("recordId", recordId, "credentialJson", credentialJson))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.valid").value(false))
                .andExpect(jsonPath("$.data.resultCode").value("REVOKED"))
                .andExpect(jsonPath("$.data.chainStatus").value("REVOKED"));
    }

    @Test
    void teacherCannotApprove() throws Exception {
        String teacherToken = login("teacher", "teacher123");
        mockMvc.perform(post("/api/grade-submissions/1/approve")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void registrationAndAdminAuthorizationWorkflow() throws Exception {
        JsonNode studentRegistration = postJsonNoAuth("/api/auth/register", Map.of(
                "username", "student_new",
                "password", "666666",
                "displayName", "新学生",
                "userNo", "S2026999",
                "role", "STUDENT"
        ));
        assertThat(studentRegistration.at("/data/canLogin").asBoolean()).isTrue();
        assertThat(studentRegistration.at("/data/account/enabled").asBoolean()).isTrue();
        assertThat(login("student_new", "666666")).isNotBlank();

        JsonNode teacherRegistration = postJsonNoAuth("/api/auth/register", Map.of(
                "username", "teacher_pending",
                "password", "666666",
                "displayName", "待授权教师",
                "userNo", "T2026999",
                "role", "TEACHER"
        ));
        assertThat(teacherRegistration.at("/data/canLogin").asBoolean()).isFalse();
        assertThat(teacherRegistration.at("/data/account/enabled").asBoolean()).isFalse();
        long pendingTeacherId = teacherRegistration.at("/data/account/id").asLong();

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", "teacher_pending",
                                "password", "666666"
                        ))))
                .andExpect(status().isBadRequest());

        String adminToken = login("admin", "666666");
        mockMvc.perform(get("/api/accounts")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].username").exists());

        mockMvc.perform(post("/api/accounts/" + pendingTeacherId + "/authorize")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.enabled").value(true));

        assertThat(login("teacher_pending", "666666")).isNotBlank();
    }

    @Test
    void systemOverviewIsPublicAndDoesNotExposeSecrets() throws Exception {
        mockMvc.perform(get("/api/system/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.chainMode").value("mock"))
                .andExpect(jsonPath("$.data.readiness").value("READY"))
                .andExpect(jsonPath("$.data.totalCourses").isNumber())
                .andExpect(jsonPath("$.data.contractConfigured").value(false))
                .andExpect(jsonPath("$.data.privateKey").doesNotExist());
    }

    private String login(String username, String password) throws Exception {
        JsonNode response = postJsonNoAuth("/api/auth/login", Map.of("username", username, "password", password));
        return response.at("/data/token").asText();
    }

    private JsonNode postJson(String path, String token, Object body) throws Exception {
        String response = mockMvc.perform(post(path)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(response);
    }

    private JsonNode postJsonNoAuth(String path, Object body) throws Exception {
        String response = mockMvc.perform(post(path)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(response);
    }
}
