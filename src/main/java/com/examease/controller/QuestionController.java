package com.examease.controller;

import com.examease.dto.QuestionDtos.QuestionRequest;
import com.examease.dto.QuestionDtos.QuestionResponse;
import com.examease.security.SecurityUtils;
import com.examease.service.QuestionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/exams/{examId}/questions")
public class QuestionController {

    private final QuestionService questionService;

    public QuestionController(QuestionService questionService) {
        this.questionService = questionService;
    }

    @PostMapping
    public ResponseEntity<QuestionResponse> add(@PathVariable Long examId,
                                                @Valid @RequestBody QuestionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(questionService.addQuestion(examId, request, SecurityUtils.getCurrentUserId()));
    }

    @GetMapping
    public ResponseEntity<List<QuestionResponse>> list(@PathVariable Long examId) {
        return ResponseEntity.ok(questionService.getQuestionsForTeacher(examId, SecurityUtils.getCurrentUserId()));
    }

    @PutMapping("/{questionId}")
    public ResponseEntity<QuestionResponse> update(@PathVariable Long examId,
                                                   @PathVariable Long questionId,
                                                   @Valid @RequestBody QuestionRequest request) {
        return ResponseEntity.ok(
            questionService.updateQuestion(examId, questionId, request, SecurityUtils.getCurrentUserId())
        );
    }

    @DeleteMapping("/{questionId}")
    public ResponseEntity<Map<String, String>> delete(@PathVariable Long examId, @PathVariable Long questionId) {
        questionService.deleteQuestion(examId, questionId, SecurityUtils.getCurrentUserId());
        return ResponseEntity.ok(Map.of("message", "Question deleted successfully."));
    }
}
