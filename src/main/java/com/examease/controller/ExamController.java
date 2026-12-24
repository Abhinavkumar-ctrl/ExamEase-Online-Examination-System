package com.examease.controller;

import com.examease.dto.ExamDtos.AccessCodeRequest;
import com.examease.dto.ExamDtos.AvailabilityRequest;
import com.examease.dto.ExamDtos.ExamRequest;
import com.examease.dto.ExamDtos.ExamResponse;
import com.examease.dto.ExamDtos.GeneratedAccessCodeResponse;
import com.examease.dto.PageResponse;
import com.examease.security.SecurityUtils;
import com.examease.service.ExamService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/exams")
public class ExamController {

    private final ExamService examService;

    public ExamController(ExamService examService) {
        this.examService = examService;
    }

    @PostMapping
    public ResponseEntity<ExamResponse> create(@Valid @RequestBody ExamRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(examService.createExam(request, SecurityUtils.getCurrentUserId()));
    }

    @GetMapping("/teacher")
    public ResponseEntity<PageResponse<ExamResponse>> teacherExams(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) Boolean published,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(
            examService.getTeacherExams(SecurityUtils.getCurrentUserId(), search, published, page, size)
        );
    }

    @GetMapping("/available")
    public ResponseEntity<PageResponse<ExamResponse>> availableExams(
        @RequestParam(required = false) String search,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "12") int size
    ) {
        return ResponseEntity.ok(
            examService.getAvailableExamsForStudent(SecurityUtils.getCurrentUserId(), search, page, size)
        );
    }

    @GetMapping("/{examId}")
    public ResponseEntity<ExamResponse> getById(@PathVariable Long examId) {
        return ResponseEntity.ok(examService.getExamDetails(
            examId,
            SecurityUtils.getCurrentUserId(),
            SecurityUtils.hasRole("ROLE_ADMIN"),
            SecurityUtils.hasRole("ROLE_TEACHER")
        ));
    }

    @PutMapping("/{examId}")
    public ResponseEntity<ExamResponse> update(@PathVariable Long examId, @Valid @RequestBody ExamRequest request) {
        return ResponseEntity.ok(examService.updateExam(examId, request, SecurityUtils.getCurrentUserId()));
    }

    @PatchMapping("/{examId}/availability")
    public ResponseEntity<ExamResponse> availability(@PathVariable Long examId,
                                                     @Valid @RequestBody AvailabilityRequest request) {
        return ResponseEntity.ok(examService.updateAvailability(examId, request.published(), SecurityUtils.getCurrentUserId()));
    }

    @GetMapping("/access-code/generate")
    public ResponseEntity<GeneratedAccessCodeResponse> generateAccessCodePreview() {
        return ResponseEntity.ok(new GeneratedAccessCodeResponse(examService.generateUniqueAccessCode()));
    }

    @PostMapping("/{examId}/access-code/generate")
    public ResponseEntity<ExamResponse> generateAndAssignAccessCode(@PathVariable Long examId) {
        return ResponseEntity.ok(examService.generateAndAssignAccessCode(examId, SecurityUtils.getCurrentUserId()));
    }

    @PatchMapping("/{examId}/access-code")
    public ResponseEntity<ExamResponse> updateAccessCode(@PathVariable Long examId,
                                                         @Valid @RequestBody AccessCodeRequest request) {
        return ResponseEntity.ok(examService.updateAccessCode(examId, request.accessCode(), SecurityUtils.getCurrentUserId()));
    }

    @PatchMapping("/{examId}/results-visibility")
    public ResponseEntity<Map<String, Object>> updateResultsVisibility(@PathVariable Long examId,
                                                                       @RequestBody Map<String, Boolean> request) {
        boolean visible = Boolean.TRUE.equals(request.get("resultsVisible"));
        boolean updated = examService.updateResultsVisibility(examId, visible, SecurityUtils.getCurrentUserId());
        return ResponseEntity.ok(Map.of("examId", examId, "resultsVisible", updated));
    }

    @GetMapping("/{examId}/results-visibility")
    public ResponseEntity<Map<String, Object>> getResultsVisibility(@PathVariable Long examId) {
        boolean visible = examService.isResultsVisible(examId);
        return ResponseEntity.ok(Map.of("examId", examId, "resultsVisible", visible));
    }

    @DeleteMapping("/{examId}")
    public ResponseEntity<Map<String, String>> delete(@PathVariable Long examId) {
        examService.deleteExam(examId, SecurityUtils.getCurrentUserId());
        return ResponseEntity.ok(Map.of("message", "Exam deleted successfully."));
    }
}
