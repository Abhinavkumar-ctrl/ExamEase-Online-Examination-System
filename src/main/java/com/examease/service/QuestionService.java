package com.examease.service;

import com.examease.dto.QuestionDtos.*;
import com.examease.entity.Exam;
import com.examease.entity.Option;
import com.examease.entity.Question;
import com.examease.exception.BadRequestException;
import com.examease.exception.ResourceNotFoundException;
import com.examease.repository.QuestionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class QuestionService {

    private final QuestionRepository questionRepository;
    private final ExamService examService;

    public QuestionService(QuestionRepository questionRepository, ExamService examService) {
        this.questionRepository = questionRepository;
        this.examService = examService;
    }

    @Transactional
    public QuestionResponse addQuestion(Long examId, QuestionRequest req, Long teacherId) {
        Exam exam = examService.getOwnedExam(examId, teacherId);
        validateOptions(req.options());

        Question q = new Question();
        q.setExam(exam);
        q.setQuestionText(req.questionText().trim());
        q.setMarks(req.marks());
        int nextOrder = req.displayOrder() != null
            ? req.displayOrder()
            : (int) questionRepository.countByExamId(examId) + 1;
        q.setDisplayOrder(nextOrder);

        for (OptionRequest optReq : req.options()) {
            Option opt = new Option();
            opt.setQuestion(q);
            opt.setOptionText(optReq.optionText().trim());
            opt.setCorrect(optReq.correct());
            q.getOptions().add(opt);
        }

        Question saved = questionRepository.save(q);
        examService.recalculateTotalMarks(exam);
        return toTeacherResponse(saved);
    }

    @Transactional
    public QuestionResponse updateQuestion(Long examId, Long questionId, QuestionRequest req, Long teacherId) {
        Exam exam = examService.getOwnedExam(examId, teacherId);
        validateOptions(req.options());

        Question q = questionRepository.findById(questionId)
            .filter(item -> item.getExam().getId().equals(examId))
            .orElseThrow(() -> new ResourceNotFoundException("Question not found in this exam."));

        q.setQuestionText(req.questionText().trim());
        q.setMarks(req.marks());
        if (req.displayOrder() != null) {
            q.setDisplayOrder(req.displayOrder());
        }

        q.getOptions().clear();
        for (OptionRequest optReq : req.options()) {
            Option opt = new Option();
            opt.setQuestion(q);
            opt.setOptionText(optReq.optionText().trim());
            opt.setCorrect(optReq.correct());
            q.getOptions().add(opt);
        }

        Question saved = questionRepository.save(q);
        examService.recalculateTotalMarks(exam);
        return toTeacherResponse(saved);
    }

    @Transactional
    public void deleteQuestion(Long examId, Long questionId, Long teacherId) {
        Exam exam = examService.getOwnedExam(examId, teacherId);
        Question q = questionRepository.findById(questionId)
            .filter(item -> item.getExam().getId().equals(examId))
            .orElseThrow(() -> new ResourceNotFoundException("Question not found in this exam."));
        questionRepository.delete(q);
        examService.recalculateTotalMarks(exam);
    }

    @Transactional(readOnly = true)
    public List<QuestionResponse> getQuestionsForTeacher(Long examId, Long teacherId) {
        examService.getOwnedExam(examId, teacherId);
        return questionRepository.findByExamIdOrderByDisplayOrderAscIdAsc(examId).stream()
            .map(this::toTeacherResponse)
            .toList();
    }

    private void validateOptions(List<OptionRequest> options) {
        if (options == null || options.size() < 2) {
            throw new BadRequestException("Each MCQ question must have at least 2 options.");
        }
        long correctCount = options.stream().filter(OptionRequest::correct).count();
        if (correctCount != 1) {
            throw new BadRequestException("Each MCQ question must have exactly ONE correct answer selected.");
        }
    }

    public QuestionResponse toTeacherResponse(Question q) {
        List<OptionResponse> opts = q.getOptions().stream()
            .map(o -> new OptionResponse(o.getId(), o.getOptionText(), o.isCorrect()))
            .toList();
        return new QuestionResponse(q.getId(), q.getExam().getId(), q.getQuestionText(), q.getMarks(), q.getDisplayOrder(), opts);
    }

    /**
     * Converts a Question entity into a sanitized Student DTO WITHOUT exposing isCorrect.
     */
    public StudentQuestionDto toStudentDto(Question q) {
        List<StudentOptionDto> opts = q.getOptions().stream()
            .map(o -> new StudentOptionDto(o.getId(), o.getOptionText()))
            .toList();
        return new StudentQuestionDto(q.getId(), q.getQuestionText(), q.getMarks(), q.getDisplayOrder(), opts);
    }
}
