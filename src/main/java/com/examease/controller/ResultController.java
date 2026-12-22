package com.examease.controller;

import com.examease.dto.ResultDtos.LeaderboardEntryDto;
import com.examease.dto.ResultDtos.ResultResponse;
import com.examease.security.SecurityUtils;
import com.examease.service.ResultService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/results")
public class ResultController {

    private final ResultService resultService;

    public ResultController(ResultService resultService) {
        this.resultService = resultService;
    }

    @GetMapping("/attempt/{attemptId}")
    public ResponseEntity<ResultResponse> byAttempt(@PathVariable Long attemptId) {
        return ResponseEntity.ok(resultService.getResultByAttempt(
            attemptId,
            SecurityUtils.getCurrentUserId(),
            SecurityUtils.hasRole("ROLE_ADMIN"),
            SecurityUtils.hasRole("ROLE_TEACHER")
        ));
    }

    @GetMapping("/my-history")
    public ResponseEntity<List<ResultResponse>> myHistory() {
        return ResponseEntity.ok(resultService.getStudentHistory(SecurityUtils.getCurrentUserId()));
    }

    @GetMapping("/exam/{examId}")
    public ResponseEntity<List<ResultResponse>> examResults(@PathVariable Long examId) {
        return ResponseEntity.ok(resultService.getResultsForExam(
            examId, SecurityUtils.getCurrentUserId(), SecurityUtils.hasRole("ROLE_ADMIN")
        ));
    }

    @GetMapping("/leaderboard")
    public ResponseEntity<List<LeaderboardEntryDto>> leaderboard(@RequestParam(required = false) Long examId) {
        return ResponseEntity.ok(resultService.getLeaderboard(examId));
    }
}
