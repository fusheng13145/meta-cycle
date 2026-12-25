package com.metacycle.user;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@SpringBootTest
@AutoConfigureMockMvc
class UserIdentityIntegrationTest {

    private static final AtomicLong STUDENT_SEQUENCE = new AtomicLong(33000000L);
    private static final byte[] TINY_PNG = new byte[] {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x01, 0x02, 0x03, 0x04
    };

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterAll
    static void cleanUploadedTestFiles() throws IOException {
        Path testUploads = Path.of("target/test-uploads").toAbsolutePath().normalize();
        if (Files.exists(testUploads)) {
            try (var paths = Files.walk(testUploads)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    if (path.startsWith(testUploads)) {
                        Files.deleteIfExists(path);
                    }
                }
            }
        }
    }

    @Test
    void shouldUpdateAndClearPersonalProfileFieldsWithValidation() throws Exception {
        TestAccount user = registerUser();
        mockMvc.perform(put("/api/v1/users/me")
                        .header("Authorization", bearer(user.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nickname", "新昵称", "phone", "13812345678", "campus", "西校区",
                                "commonLocation", "三食堂门口"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nickname").value("新昵称"))
                .andExpect(jsonPath("$.data.phone").value("13812345678"))
                .andExpect(jsonPath("$.data.commonLocation").value("三食堂门口"));

        mockMvc.perform(put("/api/v1/users/me")
                        .header("Authorization", bearer(user.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nickname", "新昵称", "phone", "", "campus", "", "commonLocation", ""))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.phone").doesNotExist())
                .andExpect(jsonPath("$.data.commonLocation").doesNotExist());

        mockMvc.perform(put("/api/v1/users/me")
                        .header("Authorization", bearer(user.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nickname", "新昵称", "phone", "123"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001));
    }

    @Test
    void shouldCompleteIdentitySubmissionRejectionResubmissionAndApprovalWithRbac() throws Exception {
        TestAccount student = registerUser();
        TestAccount admin = registerUser();

        mockMvc.perform(get("/api/v1/admin/identity-reviews").header("Authorization", bearer(student.token())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(40300));

        mockMvc.perform(put("/api/v1/users/me/identity-credential")
                        .header("Authorization", bearer(student.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("credentialUrl", "/uploads/2026/12/card-a.png"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.identityStatus").value("PENDING"));

        jdbcTemplate.update("UPDATE sys_user SET role = 'ADMIN' WHERE id = ?", admin.id());

        MvcResult listResult = mockMvc.perform(get("/api/v1/admin/identity-reviews")
                        .param("status", "PENDING").param("size", "50")
                        .header("Authorization", bearer(admin.token())))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode records = objectMapper.readTree(listResult.getResponse().getContentAsString()).path("data").path("records");
        boolean found = false;
        for (JsonNode record : records) {
            if (record.path("id").asLong() == student.id()) {
                found = true;
            }
            assertThat(record.has("passwordHash")).isFalse();
        }
        assertThat(found).isTrue();

        mockMvc.perform(post("/api/v1/admin/identity-reviews/" + student.id() + "/reject")
                        .header("Authorization", bearer(admin.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("note", " "))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/admin/identity-reviews/" + student.id() + "/reject")
                        .header("Authorization", bearer(admin.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("note", "学生证照片不清晰"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.identityStatus").value("REJECTED"));

        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", bearer(student.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.identityStatus").value("REJECTED"))
                .andExpect(jsonPath("$.data.identityReviewNote").value("学生证照片不清晰"));

        mockMvc.perform(put("/api/v1/users/me/identity-credential")
                        .header("Authorization", bearer(student.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("credentialUrl", "/uploads/2026/12/card-b.png"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.identityStatus").value("PENDING"))
                .andExpect(jsonPath("$.data.identityReviewNote").doesNotExist());

        mockMvc.perform(post("/api/v1/admin/identity-reviews/" + student.id() + "/approve")
                        .header("Authorization", bearer(admin.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("note", "核验通过"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.identityStatus").value("VERIFIED"));

        mockMvc.perform(put("/api/v1/users/me/identity-credential")
                        .header("Authorization", bearer(student.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("credentialUrl", "/uploads/2026/12/other.png"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/admin/identity-reviews/" + student.id() + "/approve")
                        .header("Authorization", bearer(admin.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("note", "重复处理"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40900));
    }

    @Test
    void shouldValidateAndServeUploadedImagesWhileProtectingUploadEndpoint() throws Exception {
        TestAccount user = registerUser();
        MockMultipartFile validPng = new MockMultipartFile("file", "campus.png", "image/png", TINY_PNG);

        mockMvc.perform(multipart("/api/v1/uploads/images").file(validPng))
                .andExpect(status().isUnauthorized());

        MvcResult uploadResult = mockMvc.perform(multipart("/api/v1/uploads/images").file(validPng)
                        .header("Authorization", bearer(user.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.url").value(org.hamcrest.Matchers.startsWith("/uploads/")))
                .andReturn();
        String url = objectMapper.readTree(uploadResult.getResponse().getContentAsString())
                .path("data").path("url").asText();

        MvcResult served = mockMvc.perform(get(url))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(served.getResponse().getContentAsByteArray()).isEqualTo(TINY_PNG);

        MockMultipartFile fakePng = new MockMultipartFile("file", "fake.png", "image/png", "plain text".getBytes());
        mockMvc.perform(multipart("/api/v1/uploads/images").file(fakePng)
                        .header("Authorization", bearer(user.token())))
                .andExpect(status().isBadRequest());
    }

    private TestAccount registerUser() throws Exception {
        String studentNo = String.valueOf(STUDENT_SEQUENCE.incrementAndGet());
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "studentNo", studentNo, "password", "Campus2026", "campus", "主校区"))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return new TestAccount(
                body.path("data").path("token").asText(),
                body.path("data").path("user").path("id").asLong());
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private record TestAccount(String token, Long id) {
    }
}
