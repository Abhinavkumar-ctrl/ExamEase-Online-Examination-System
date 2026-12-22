package com.examease;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * End-to-end integration test exercising Spring Security RBAC, JPA persistence,
 * answer-leak prevention, server-side evaluation, duplicate submission protection,
 * and health check actuator endpoint.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ExamEaseIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @Test
    void actuatorHealth_returnsUp() throws Exception {
        mockMvc.perform(get("/actuator/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void fullExamLifecycle_enforcesRbacHidesAnswersAndPreventsDuplicateSubmit() throws Exception {
        // 1. Register Teacher & Student
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "fullName", "Prof. Integration",
                    "email", "teacher.it@test.local",
                    "password", "TeacherPass123!",
                    "role", "TEACHER"
                ))))
            .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "fullName", "Student Integration",
                    "email", "student.it@test.local",
                    "password", "StudentPass123!",
                    "role", "STUDENT"
                ))))
            .andExpect(status().isCreated());

        // 2. Teacher logs in, creates exam, adds MCQ, publishes
        MockHttpSession teacherSession = loginAndGetSession("teacher.it@test.local", "TeacherPass123!");

        MvcResult examRes = mockMvc.perform(post("/api/exams")
                .session(teacherSession)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "title", "Integration Test Quiz",
                    "description", "Automated flow check",
                    "instructions", "Read carefully",
                    "durationMinutes", 15,
                    "startTime", LocalDateTime.now().minusMinutes(5).toString(),
                    "endTime", LocalDateTime.now().plusHours(2).toString()
                ))))
            .andExpect(status().isCreated())
            .andReturn();

        long examId = objectMapper.readTree(examRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult qRes = mockMvc.perform(post("/api/exams/" + examId + "/questions")
                .session(teacherSession)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "questionText", "Which HTTP status means Created?",
                    "marks", 5.0,
                    "options", new Object[]{
                        Map.of("optionText", "200 OK", "correct", false),
                        Map.of("optionText", "201 Created", "correct", true)
                    }
                ))))
            .andExpect(status().isCreated())
            .andReturn();

        JsonNode qJson = objectMapper.readTree(qRes.getResponse().getContentAsString());
        long questionId = qJson.get("id").asLong();
        long correctOptionId = qJson.get("options").get(1).get("id").asLong();

        mockMvc.perform(patch("/api/exams/" + examId + "/availability")
                .session(teacherSession)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"published\": true}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.published").value(true));

        // 3. Student logs in & is BLOCKED from Admin and Teacher endpoints
        MockHttpSession studentSession = loginAndGetSession("student.it@test.local", "StudentPass123!");

        mockMvc.perform(get("/api/admin/users").session(studentSession))
            .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/exams").session(studentSession)
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isForbidden());

        // 4. Student starts attempt & verifies NO 'correct' field leaked
        MvcResult startRes = mockMvc.perform(post("/api/attempts/exams/" + examId + "/start")
                .session(studentSession))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.questions[0].options[0].correct").doesNotExist())
            .andExpect(jsonPath("$.questions[0].options[1].correct").doesNotExist())
            .andReturn();

        String startBody = startRes.getResponse().getContentAsString();
        assertFalse(startBody.contains("\"correct\""), "Student payload must never expose 'correct'");
        long attemptId = objectMapper.readTree(startBody).get("attemptId").asLong();

        // 5. Student submits correct answer -> backend grades 5/5 (100%, A+)
        mockMvc.perform(post("/api/attempts/" + attemptId + "/submit")
                .session(studentSession)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "answers", new Object[]{
                        Map.of("questionId", questionId, "selectedOptionId", correctOptionId)
                    }
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.scoreObtained").value(5.0))
            .andExpect(jsonPath("$.percentage").value(100.0))
            .andExpect(jsonPath("$.grade").value("A+"));

        // 6. Duplicate submit is rejected with 409 Conflict
        mockMvc.perform(post("/api/attempts/" + attemptId + "/submit")
                .session(studentSession)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"answers\": []}"))
            .andExpect(status().isConflict());

        // 7. Leaderboard reflects graded student
        mockMvc.perform(get("/api/results/leaderboard").session(studentSession))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))))
            .andExpect(jsonPath("$[0].studentName").value("Student Integration"));
    }

    private MockHttpSession loginAndGetSession(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
            .andExpect(status().isOk())
            .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }
}
