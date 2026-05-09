package com.example.Nurse.controller;

import com.example.Nurse.dto.*;
import com.example.Nurse.service.AdminQuestionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/questions")
@RequiredArgsConstructor
public class AdminQuestionController {

    private final AdminQuestionService adminQuestionService;

    /**
     * Get all questions (active and inactive)
     * GET /api/admin/questions
     */
    @GetMapping
    public ResponseEntity<List<QuestionDetailResponse>> getAllQuestions(HttpServletRequest httpRequest) {
        List<QuestionDetailResponse> questions = adminQuestionService.getAllQuestions(httpRequest);
        return ResponseEntity.ok(questions);
    }

    /**
     * Get question by ID
     * GET /api/admin/questions/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<QuestionDetailResponse> getQuestionById(
            @PathVariable Long id,
            HttpServletRequest httpRequest) {

        QuestionDetailResponse question = adminQuestionService.getQuestionById(id, httpRequest);
        return ResponseEntity.ok(question);
    }

    /**
     * Create new question
     * POST /api/admin/questions
     */
    @PostMapping
    public ResponseEntity<QuestionDetailResponse> createQuestion(
            @RequestBody CreateQuestionRequest request,
            HttpServletRequest httpRequest) {

        QuestionDetailResponse question = adminQuestionService.createQuestion(request, httpRequest);
        return ResponseEntity.status(HttpStatus.CREATED).body(question);
    }

    /**
     * Update existing question
     * PUT /api/admin/questions/{id}
     */
    @PutMapping("/{id}")
    public ResponseEntity<QuestionDetailResponse> updateQuestion(
            @PathVariable Long id,
            @RequestBody UpdateQuestionRequest request,
            HttpServletRequest httpRequest) {

        QuestionDetailResponse question = adminQuestionService.updateQuestion(id, request, httpRequest);
        return ResponseEntity.ok(question);
    }

    /**
     * Delete question (soft delete - set inactive)
     * DELETE /api/admin/questions/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteQuestion(
            @PathVariable Long id,
            HttpServletRequest httpRequest) {

        adminQuestionService.deleteQuestion(id, httpRequest);
        return ResponseEntity.ok(Map.of("message", "Question deactivated successfully"));
    }

    /**
     * Hard delete question (permanently remove)
     * DELETE /api/admin/questions/{id}/hard
     */
    @DeleteMapping("/{id}/hard")
    public ResponseEntity<Map<String, String>> hardDeleteQuestion(
            @PathVariable Long id,
            HttpServletRequest httpRequest) {

        adminQuestionService.hardDeleteQuestion(id, httpRequest);
        return ResponseEntity.ok(Map.of("message", "Question deleted permanently"));
    }

    /**
     * Toggle question active status
     * PATCH /api/admin/questions/{id}/toggle
     */
    @PatchMapping("/{id}/toggle")
    public ResponseEntity<QuestionDetailResponse> toggleQuestionStatus(
            @PathVariable Long id,
            HttpServletRequest httpRequest) {

        QuestionDetailResponse question = adminQuestionService.toggleQuestionStatus(id, httpRequest);
        return ResponseEntity.ok(question);
    }

    /**
     * Reorder questions (drag and drop)
     * POST /api/admin/questions/reorder
     */
    @PostMapping("/reorder")
    public ResponseEntity<List<QuestionDetailResponse>> reorderQuestions(
            @RequestBody ReorderQuestionsRequest request,
            HttpServletRequest httpRequest) {

        List<QuestionDetailResponse> questions = adminQuestionService.reorderQuestions(request, httpRequest);
        return ResponseEntity.ok(questions);
    }

    /**
     * Bulk activate/deactivate questions
     * POST /api/admin/questions/bulk-update
     */
    @PostMapping("/bulk-update")
    public ResponseEntity<Map<String, String>> bulkUpdateStatus(
            @RequestBody Map<String, Object> request,
            HttpServletRequest httpRequest) {

        @SuppressWarnings("unchecked")
        List<Long> questionIds = (List<Long>) request.get("questionIds");
        Boolean isActive = (Boolean) request.get("isActive");

        adminQuestionService.bulkUpdateStatus(questionIds, isActive, httpRequest);
        return ResponseEntity.ok(Map.of("message", "Questions updated successfully"));
    }
}