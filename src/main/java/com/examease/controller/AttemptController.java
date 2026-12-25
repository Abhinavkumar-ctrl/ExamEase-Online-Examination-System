package com.examease.controller;

import com.examease.dto.AttemptDtos.*;
import com.examease.dto.ResultDtos.ResultResponse;
import com.examease.security.SecurityUtils;
import com.examease.service.ExamAttemptService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/attempts")
public class AttemptController {

    private final ExamAttemptService attemptService;

    public AttemptController(ExamAttemptService attemptService) {
        this.attemptService = attemptService;
    }

    @PostMapping("/exams/{examId}/start")
    public ResponseEntity<AttemptViewResponse> start(@PathVariable Long examId,
                                                     @RequestBody(required = false) StartAttemptRequest request) {
        String accessCode = request != null ? request.accessCode() : null;
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(attemptService.startAttempt(examId, accessCode, SecurityUtils.getCurrentUserId()));
    }

    @GetMapping("/{attemptId}")
    public ResponseEntity<AttemptViewResponse> view(@PathVariable Long attemptId) {
        return ResponseEntity.ok(attemptService.getAttemptView(attemptId, SecurityUtils.getCurrentUserId()));
    }

    @PutMapping("/{attemptId}/answer")
    public ResponseEntity<SavedAnswerDto> saveAnswer(@PathVariable Long attemptId,
                                                     @Valid @RequestBody SubmitAnswerItem item) {
        return ResponseEntity.ok(attemptService.saveSingleAnswer(attemptId, item, SecurityUtils.getCurrentUserId()));
    }

    @PutMapping("/{attemptId}/questions/{questionId}/flag")
    public ResponseEntity<FlagQuestionResponse> toggleFlag(@PathVariable Long attemptId,
                                                           @PathVariable Long questionId,
                                                           @Valid @RequestBody FlagQuestionRequest request) {
        return ResponseEntity.ok(attemptService.toggleQuestionFlag(
            attemptId, questionId, Boolean.TRUE.equals(request.flagged()), SecurityUtils.getCurrentUserId()
        ));
    }

    @GetMapping("/{attemptId}/flagged")
    public ResponseEntity<FlaggedQuestionsResponse> getFlagged(@PathVariable Long attemptId) {
        return ResponseEntity.ok(attemptService.getFlaggedQuestions(attemptId, SecurityUtils.getCurrentUserId()));
    }

    @PostMapping("/{attemptId}/submit")
    public ResponseEntity<ResultResponse> submit(@PathVariable Long attemptId,
                                                 @RequestBody(required = false) SubmitAttemptRequest request) {
        return ResponseEntity.ok(attemptService.submitAttempt(attemptId, request, SecurityUtils.getCurrentUserId()));
    }

    @GetMapping("/exam/{examId}")
    public ResponseEntity<List<AttemptSummaryDto>> examAttempts(@PathVariable Long examId) {
        return ResponseEntity.ok(attemptService.getAttemptsForExam(
            examId, SecurityUtils.getCurrentUserId(), SecurityUtils.hasRole("ROLE_ADMIN")
        ));
    }
}
