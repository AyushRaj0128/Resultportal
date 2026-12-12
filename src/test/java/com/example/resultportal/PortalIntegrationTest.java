package com.example.resultportal;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"test", "demo"})
class PortalIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    private String loginAndGetToken(String email, String password) throws Exception {
        String body = "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode node = objectMapper.readTree(res.getResponse().getContentAsString());
        return node.get("token").asText();
    }

    @Test
    void fr01_fr05_loginSuccessFailureAndLockout() throws Exception {
        String adminToken = loginAndGetToken("admin@demo.edu", "Admin@123");
        // Create a dedicated user to test lockout without locking demo users
        mockMvc.perform(post("/api/admin/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"locktest@demo.edu\",\"password\":\"Pass1234\",\"role\":\"TEACHER\"}"))
                .andExpect(status().isCreated());

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"locktest@demo.edu\",\"password\":\"WrongPass1\"}"))
                    .andExpect(status().isUnauthorized());
        }
        // Even correct password is now locked
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"locktest@demo.edu\",\"password\":\"Pass1234\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", containsString("locked")));
    }

    @Test
    void nfr01_roleAccessMatrix() throws Exception {
        String studentToken = loginAndGetToken("student1@demo.edu", "Student@123");
        // Student1 cannot access student2's profile (403)
        mockMvc.perform(get("/api/students/2")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        // Student1 cannot see unpublished results (semester 1 is OPEN in demo)
        mockMvc.perform(get("/api/students/1/marks?semesterId=1")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        // Teacher1 cannot access offering 2 (assigned to teacher2)
        String teacherToken = loginAndGetToken("teacher1@demo.edu", "Teacher@123");
        mockMvc.perform(get("/api/offerings/2/marks")
                        .header("Authorization", "Bearer " + teacherToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void fr15_csvImportWithInvalidRowsReportsErrorsAndImportsValid() throws Exception {
        String adminToken = loginAndGetToken("admin@demo.edu", "Admin@123");
        String csv = "rollNumber,email,firstName,lastName,dob,gender,programCode,admissionYear,currentSemester\n"
                + "CSV2026001,csv1@demo.edu,Valid,Student,2005-03-10,MALE,BTECH-CSE,2026,1\n"
                + "CSV2026002,bad-email,Invalid,Student,2005-03-10,FEMALE,BTECH-CSE,2026,1\n";
        MockMultipartFile file = new MockMultipartFile("file", "students.csv", "text/csv", csv.getBytes());

        mockMvc.perform(multipart("/api/students/import")
                        .file(file)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.importedCount").value(1))
                .andExpect(jsonPath("$.errors", hasSize(1)));
    }

    @Test
    void fr36_fr40_fr47_endToEndResultProcessingPublishAndPdfVerify() throws Exception {
        String adminToken = loginAndGetToken("admin@demo.edu", "Admin@123");
        String teacherToken = loginAndGetToken("teacher1@demo.edu", "Teacher@123");
        String studentToken = loginAndGetToken("student1@demo.edu", "Student@123");

        // Process results for semester 1
        mockMvc.perform(post("/api/semesters/1/results/process")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStudentsProcessed").value(30));

        // Lock semester -> teacher marks entry blocked
        mockMvc.perform(patch("/api/semesters/1/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"LOCKED\",\"reason\":\"Ready for lock\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/offerings/1/marks")
                        .header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"entries\":[{\"enrollmentId\":1,\"componentId\":1,\"marksObtained\":15,\"absent\":false}]}"))
                .andExpect(status().isForbidden());

        // Publish semester
        mockMvc.perform(patch("/api/semesters/1/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PUBLISHED\",\"reason\":\"Publish\"}"))
                .andExpect(status().isOk());

        // Student1 can now download PDF report card
        mockMvc.perform(get("/api/reports/students/1/report-card?semesterId=1")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));
    }

    @Test
    void nfr04_concurrentMarksUpdateRaisesConflict409() throws Exception {
        String adminToken = loginAndGetToken("admin@demo.edu", "Admin@123");
        // Offering 1, enrollment 1, component 1 has version 0 initially (or current version); sending stale version 999 triggers 409
        mockMvc.perform(put("/api/offerings/1/marks")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Test\",\"entries\":[{\"enrollmentId\":1,\"componentId\":1,\"marksObtained\":18,\"absent\":false,\"version\":999}]}"))
                .andExpect(status().isConflict());
    }
}
