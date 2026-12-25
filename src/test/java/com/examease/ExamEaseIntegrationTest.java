package com.examease;

import com.examease.entity.AttemptStatus;
import com.examease.entity.ExamAttempt;
import com.examease.repository.ExamAttemptRepository;
import com.examease.repository.ResultRepository;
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
    @Autowired private ExamAttemptRepository examAttemptRepository;
    @Autowired private ResultRepository resultRepository;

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

    @Test
    void examAccessCode_enforcesBackendValidationHidesFromStudentsAndPreventsDirectBypass() throws Exception {
        // Register Teacher 1, Teacher 2, and Student
        registerUser("Prof. Code Owner", "teacher.code1@test.local", "TeacherPass123!", "TEACHER");
        registerUser("Prof. Other", "teacher.code2@test.local", "TeacherPass123!", "TEACHER");
        registerUser("Student Code", "student.code@test.local", "StudentPass123!", "STUDENT");

        MockHttpSession teacher1 = loginAndGetSession("teacher.code1@test.local", "TeacherPass123!");
        MockHttpSession teacher2 = loginAndGetSession("teacher.code2@test.local", "TeacherPass123!");
        MockHttpSession student = loginAndGetSession("student.code@test.local", "StudentPass123!");

        // Teacher 1 creates Exam 1 with custom access code
        long exam1Id = createExamWithQuestionAndPublish(teacher1, "Protected Exam 1", "DEVOPS-2026");

        // Teacher 1 creates Exam 2 and generates a unique access code
        long exam2Id = createExamWithQuestionAndPublish(teacher1, "Protected Exam 2", null);
        MvcResult genRes = mockMvc.perform(post("/api/exams/" + exam2Id + "/access-code/generate")
                .session(teacher1))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.requiresAccessCode").value(true))
            .andExpect(jsonPath("$.accessCode", startsWith("EXM-")))
            .andReturn();
        String exam2Code = objectMapper.readTree(genRes.getResponse().getContentAsString()).get("accessCode").asText();

        // Duplicate access code across exams is rejected (409 Conflict)
        mockMvc.perform(patch("/api/exams/" + exam2Id + "/access-code")
                .session(teacher1)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("accessCode", "DEVOPS-2026"))))
            .andExpect(status().isConflict());

        // RBAC: Student and non-owner teacher cannot generate or modify access codes
        mockMvc.perform(get("/api/exams/access-code/generate").session(student))
            .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/exams/" + exam1Id + "/access-code")
                .session(student)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"accessCode\": \"HACK123\"}"))
            .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/exams/" + exam1Id + "/access-code")
                .session(teacher2)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"accessCode\": \"OTHER123\"}"))
            .andExpect(status().isForbidden());

        // Student listing and exam details NEVER leak the actual accessCode
        mockMvc.perform(get("/api/exams/available").session(student))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[?(@.id == " + exam1Id + ")].requiresAccessCode").value(hasItem(true)))
            .andExpect(jsonPath("$.content[?(@.id == " + exam1Id + ")].accessCode").value(everyItem(nullValue())));

        mockMvc.perform(get("/api/exams/" + exam1Id).session(student))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.requiresAccessCode").value(true))
            .andExpect(jsonPath("$.accessCode").doesNotExist());

        // Direct API call without code -> 400 Bad Request
        mockMvc.perform(post("/api/attempts/exams/" + exam1Id + "/start")
                .session(student))
            .andExpect(status().isBadRequest());

        // Direct API call with wrong code -> 403 Forbidden
        mockMvc.perform(post("/api/attempts/exams/" + exam1Id + "/start")
                .session(student)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"accessCode\": \"WRONG-999\"}"))
            .andExpect(status().isForbidden());

        // Cross-exam access code (Exam 2's code used on Exam 1) -> 403 Forbidden
        mockMvc.perform(post("/api/attempts/exams/" + exam1Id + "/start")
                .session(student)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("accessCode", exam2Code))))
            .andExpect(status().isForbidden());

        // Valid access code starts attempt -> 201 Created
        mockMvc.perform(post("/api/attempts/exams/" + exam1Id + "/start")
                .session(student)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("accessCode", "DEVOPS-2026"))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    void questionBookmarking_persistsAcrossReloadAndDoesNotAffectAnswersOrMarks() throws Exception {
        registerUser("Prof. Bookmark", "teacher.bm@test.local", "TeacherPass123!", "TEACHER");
        registerUser("Student Bookmark", "student.bm@test.local", "StudentPass123!", "STUDENT");
        registerUser("Other Student", "student.bm2@test.local", "StudentPass123!", "STUDENT");

        MockHttpSession teacher = loginAndGetSession("teacher.bm@test.local", "TeacherPass123!");
        MockHttpSession student = loginAndGetSession("student.bm@test.local", "StudentPass123!");
        MockHttpSession otherStudent = loginAndGetSession("student.bm2@test.local", "StudentPass123!");

        // Create exam with 2 questions (3.0 marks + 2.0 marks = 5.0 total)
        MvcResult examRes = mockMvc.perform(post("/api/exams")
                .session(teacher)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "title", "Bookmark Flow Quiz",
                    "description", "Testing question bookmarking",
                    "instructions", "Flag tricky items",
                    "durationMinutes", 20,
                    "startTime", LocalDateTime.now().minusMinutes(5).toString(),
                    "endTime", LocalDateTime.now().plusHours(2).toString()
                ))))
            .andExpect(status().isCreated())
            .andReturn();
        long examId = objectMapper.readTree(examRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult q1Res = mockMvc.perform(post("/api/exams/" + examId + "/questions")
                .session(teacher)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "questionText", "Q1: Container runtime?",
                    "marks", 3.0,
                    "displayOrder", 1,
                    "options", new Object[]{
                        Map.of("optionText", "Docker", "correct", true),
                        Map.of("optionText", "Notepad", "correct", false)
                    }
                ))))
            .andExpect(status().isCreated())
            .andReturn();
        JsonNode q1Json = objectMapper.readTree(q1Res.getResponse().getContentAsString());
        long q1Id = q1Json.get("id").asLong();
        long q1CorrectOptId = q1Json.get("options").get(0).get("id").asLong();

        MvcResult q2Res = mockMvc.perform(post("/api/exams/" + examId + "/questions")
                .session(teacher)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "questionText", "Q2: Version control?",
                    "marks", 2.0,
                    "displayOrder", 2,
                    "options", new Object[]{
                        Map.of("optionText", "Git", "correct", true),
                        Map.of("optionText", "Paint", "correct", false)
                    }
                ))))
            .andExpect(status().isCreated())
            .andReturn();
        long q2Id = objectMapper.readTree(q2Res.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(patch("/api/exams/" + examId + "/availability")
                .session(teacher)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"published\": true}"))
            .andExpect(status().isOk());

        // Start attempt
        MvcResult startRes = mockMvc.perform(post("/api/attempts/exams/" + examId + "/start")
                .session(student))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.flaggedQuestionIds", hasSize(0)))
            .andReturn();
        long attemptId = objectMapper.readTree(startRes.getResponse().getContentAsString()).get("attemptId").asLong();

        // Student answers Q1 correctly and flags both Q1 (answered) and Q2 (unanswered)
        mockMvc.perform(put("/api/attempts/" + attemptId + "/answer")
                .session(student)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "questionId", q1Id,
                    "selectedOptionId", q1CorrectOptId
                ))))
            .andExpect(status().isOk());

        mockMvc.perform(put("/api/attempts/" + attemptId + "/questions/" + q1Id + "/flag")
                .session(student)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"flagged\": true}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.flagged").value(true))
            .andExpect(jsonPath("$.flaggedCount").value(1));

        mockMvc.perform(put("/api/attempts/" + attemptId + "/questions/" + q2Id + "/flag")
                .session(student)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"flagged\": true}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.flagged").value(true))
            .andExpect(jsonPath("$.flaggedCount").value(2));

        // Another student cannot flag or read flagged questions on this attempt
        mockMvc.perform(put("/api/attempts/" + attemptId + "/questions/" + q1Id + "/flag")
                .session(otherStudent)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"flagged\": false}"))
            .andExpect(status().isForbidden());

        // Reload attempt view -> preserves saved answer AND both flagged IDs without marking Q2 answered
        mockMvc.perform(get("/api/attempts/" + attemptId).session(student))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.savedAnswers", hasSize(1)))
            .andExpect(jsonPath("$.savedAnswers[0].questionId").value(q1Id))
            .andExpect(jsonPath("$.savedAnswers[0].selectedOptionId").value(q1CorrectOptId))
            .andExpect(jsonPath("$.flaggedQuestionIds", hasSize(2)))
            .andExpect(jsonPath("$.flaggedQuestionIds", containsInAnyOrder((int) q1Id, (int) q2Id)));

        // Unflag Q2
        mockMvc.perform(put("/api/attempts/" + attemptId + "/questions/" + q2Id + "/flag")
                .session(student)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"flagged\": false}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.flagged").value(false))
            .andExpect(jsonPath("$.flaggedCount").value(1));

        mockMvc.perform(get("/api/attempts/" + attemptId + "/flagged").session(student))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.flaggedCount").value(1))
            .andExpect(jsonPath("$.flaggedQuestionIds[0]").value(q1Id));

        // Submit attempt -> Q1 is STILL flagged, and flagging did NOT change answer or marks (3.0/5.0 = 60%)
        mockMvc.perform(post("/api/attempts/" + attemptId + "/submit")
                .session(student)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"answers\": []}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.scoreObtained").value(3.0))
            .andExpect(jsonPath("$.totalMarks").value(5.0))
            .andExpect(jsonPath("$.percentage").value(60.0))
            .andExpect(jsonPath("$.correctCount").value(1))
            .andExpect(jsonPath("$.unansweredCount").value(1));

        // Cannot flag after submission
        mockMvc.perform(put("/api/attempts/" + attemptId + "/questions/" + q1Id + "/flag")
                .session(student)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"flagged\": false}"))
            .andExpect(status().isConflict());
    }

    @Test
    void questionBookmarking_whenExpired_persistsExpiredStatusAndResultWithoutRollback() throws Exception {
        registerUser("Prof. Expired Flag", "teacher.expflag@test.local", "TeacherPass123!", "TEACHER");
        registerUser("Student Expired Flag", "student.expflag@test.local", "StudentPass123!", "STUDENT");

        MockHttpSession teacher = loginAndGetSession("teacher.expflag@test.local", "TeacherPass123!");
        MockHttpSession student = loginAndGetSession("student.expflag@test.local", "StudentPass123!");

        long examId = createExamWithQuestionAndPublish(teacher, "Expired Flag Exam", null);

        MvcResult startRes = mockMvc.perform(post("/api/attempts/exams/" + examId + "/start")
                .session(student))
            .andExpect(status().isCreated())
            .andReturn();
        JsonNode startJson = objectMapper.readTree(startRes.getResponse().getContentAsString());
        long attemptId = startJson.get("attemptId").asLong();
        long questionId = startJson.get("questions").get(0).get("id").asLong();

        ExamAttempt attempt = examAttemptRepository.findById(attemptId).orElseThrow();
        attempt.setDeadlineAt(LocalDateTime.now().minusSeconds(45));
        examAttemptRepository.save(attempt);

        mockMvc.perform(put("/api/attempts/" + attemptId + "/questions/" + questionId + "/flag")
                .session(student)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"flagged\": true}"))
            .andExpect(status().isGone());

        ExamAttempt updated = examAttemptRepository.findById(attemptId).orElseThrow();
        assertEquals(AttemptStatus.EXPIRED, updated.getStatus());
        assertNotNull(updated.getSubmittedAt());
        assertTrue(resultRepository.findByAttemptId(attemptId).isPresent());
    }

    private void registerUser(String fullName, String email, String password, String role) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "fullName", fullName,
                    "email", email,
                    "password", password,
                    "role", role
                ))))
            .andExpect(status().isCreated());
    }

    private long createExamWithQuestionAndPublish(MockHttpSession teacherSession, String title, String accessCode) throws Exception {
        var payload = new java.util.HashMap<String, Object>();
        payload.put("title", title);
        payload.put("description", "Automated flow check");
        payload.put("instructions", "Read carefully");
        payload.put("durationMinutes", 15);
        payload.put("startTime", LocalDateTime.now().minusMinutes(5).toString());
        payload.put("endTime", LocalDateTime.now().plusHours(2).toString());
        if (accessCode != null) {
            payload.put("accessCode", accessCode);
        }

        MvcResult examRes = mockMvc.perform(post("/api/exams")
                .session(teacherSession)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andExpect(status().isCreated())
            .andReturn();
        long examId = objectMapper.readTree(examRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/exams/" + examId + "/questions")
                .session(teacherSession)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "questionText", "Sample MCQ?",
                    "marks", 2.0,
                    "options", new Object[]{
                        Map.of("optionText", "Correct", "correct", true),
                        Map.of("optionText", "Wrong", "correct", false)
                    }
                ))))
            .andExpect(status().isCreated());

        mockMvc.perform(patch("/api/exams/" + examId + "/availability")
                .session(teacherSession)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"published\": true}"))
            .andExpect(status().isOk());

        return examId;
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
