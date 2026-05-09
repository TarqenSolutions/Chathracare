package com.example.Nurse.service;

import com.example.Nurse.dto.*;
import com.example.Nurse.entity.ScreeningQuestion;
import com.example.Nurse.repository.ScreeningQuestionRepository;
import com.example.Nurse.security.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminQuestionService {
    private final ScreeningQuestionRepository screeningQuestionRepository;
    private final JwtUtil jwtUtil;
    private final AuditService auditService;

    public List<QuestionDetailResponse> getAllQuestions(HttpServletRequest httpServletRequest) {
        checkAdminAccess(httpServletRequest);
        List<ScreeningQuestion> questions = screeningQuestionRepository.findAllByOrderByDisplayOrderAsc();
        return questions.stream()
                .map(this::mapToDetailResponse)
                .collect(Collectors.toList());
    }

    public QuestionDetailResponse getQuestionById(Long id, HttpServletRequest httpServletRequest) {
        checkAdminAccess(httpServletRequest);
        ScreeningQuestion question = screeningQuestionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Question not found"));
        return mapToDetailResponse(question);
    }

    @Transactional
    public QuestionDetailResponse createQuestion(CreateQuestionRequest createQuestionRequest,
            HttpServletRequest httpServletRequest) {
        checkAdminAccess(httpServletRequest);
        if (screeningQuestionRepository.findByCode(createQuestionRequest.getCode()) != null) {
            throw new RuntimeException("Question code already exists: " + createQuestionRequest.getCode());
        }
        ScreeningQuestion.QuestionType questionType;
        try {
            questionType = ScreeningQuestion.QuestionType.valueOf(createQuestionRequest.getQuestionType());
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("Invalid question type. Must be: TEXT, YES_NO, NUMBER, DROPDOWN, MULTILINE");
        }

        ScreeningQuestion question = ScreeningQuestion.builder()
                .questionText(createQuestionRequest.getQuestionText())
                .code(createQuestionRequest.getCode().toUpperCase())
                .questionType(questionType)
                .category(createQuestionRequest.getCategory())
                .options(createQuestionRequest.getOptions())
                .displayOrder(
                        createQuestionRequest.getDisplayOrder() != null ? createQuestionRequest.getDisplayOrder() : 0)
                .isActive(true)
                .build();

        ScreeningQuestion saved = screeningQuestionRepository.save(question);
        auditService.logCreate("ScreeningQuestion", String.valueOf(saved.getId()), saved, httpServletRequest);
        return mapToDetailResponse(saved);
    }

    @Transactional
    public QuestionDetailResponse updateQuestion(Long id, UpdateQuestionRequest request,
            HttpServletRequest httpRequest) {
        checkAdminAccess(httpRequest);

        ScreeningQuestion question = screeningQuestionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Question not found"));

        if (request.getCode() != null && !request.getCode().equals(question.getCode())) {
            ScreeningQuestion existingWithCode = screeningQuestionRepository.findByCode(request.getCode());
            if (existingWithCode != null && !existingWithCode.getId().equals(id)) {
                throw new RuntimeException("Question code already exists: " + request.getCode());
            }
            question.setCode(request.getCode().toUpperCase());
        }

        if (request.getQuestionText() != null) {
            question.setQuestionText(request.getQuestionText());
        }

        if (request.getQuestionType() != null) {
            try {
                ScreeningQuestion.QuestionType questionType = ScreeningQuestion.QuestionType
                        .valueOf(request.getQuestionType());
                question.setQuestionType(questionType);
            } catch (IllegalArgumentException e) {
                throw new RuntimeException("Invalid question type. Must be: TEXT, YES_NO, NUMBER, DROPDOWN, MULTILINE");
            }
        }

        if (request.getOptions() != null) {
            question.setOptions(request.getOptions());
        }

        if (request.getCategory() != null) {
            question.setCategory(request.getCategory());
        }

        if (request.getDisplayOrder() != null) {
            question.setDisplayOrder(request.getDisplayOrder());
        }

        if (request.getIsActive() != null) {
            question.setIsActive(request.getIsActive());
        }

        ScreeningQuestion updated = screeningQuestionRepository.save(question);
        auditService.logUpdate("ScreeningQuestion", String.valueOf(id), null, updated, httpRequest);
        return mapToDetailResponse(updated);
    }

    @Transactional
    public void deleteQuestion(Long id, HttpServletRequest httpRequest) {
        checkAdminAccess(httpRequest);

        ScreeningQuestion question = screeningQuestionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Question not found"));

        question.setIsActive(false);
        screeningQuestionRepository.save(question);
        auditService.logFieldChange("ScreeningQuestion", String.valueOf(id), "isActive", "true", "false", httpRequest);
    }

    @Transactional
    public void hardDeleteQuestion(Long id, HttpServletRequest httpRequest) {
        checkAdminAccess(httpRequest);

        ScreeningQuestion question = screeningQuestionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Question not found"));

        auditService.logDelete("ScreeningQuestion", String.valueOf(id), question, httpRequest);
        screeningQuestionRepository.delete(question);
    }

    @Transactional
    public QuestionDetailResponse toggleQuestionStatus(Long id, HttpServletRequest httpRequest) {
        checkAdminAccess(httpRequest);

        ScreeningQuestion question = screeningQuestionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Question not found"));

        question.setIsActive(!question.getIsActive());
        ScreeningQuestion updated = screeningQuestionRepository.save(question);
        auditService.logFieldChange("ScreeningQuestion", String.valueOf(id),
                "isActive", String.valueOf(!updated.getIsActive()), String.valueOf(updated.getIsActive()), httpRequest);
        return mapToDetailResponse(updated);
    }

    @Transactional
    public List<QuestionDetailResponse> reorderQuestions(ReorderQuestionsRequest request,
            HttpServletRequest httpRequest) {
        checkAdminAccess(httpRequest);

        for (ReorderQuestionsRequest.QuestionOrder order : request.getQuestions()) {
            ScreeningQuestion question = screeningQuestionRepository.findById(order.getId())
                    .orElseThrow(() -> new RuntimeException("Question not found: " + order.getId()));

            question.setDisplayOrder(order.getDisplayOrder());
            screeningQuestionRepository.save(question);
            auditService.logFieldChange("ScreeningQuestion", String.valueOf(order.getId()),
                    "displayOrder", null, String.valueOf(order.getDisplayOrder()), httpRequest);
        }

        return screeningQuestionRepository.findByIsActiveTrueOrderByDisplayOrder()
                .stream()
                .map(this::mapToDetailResponse)
                .collect(Collectors.toList());
    }

    public List<QuestionResponse> getActiveQuestions() {
        List<ScreeningQuestion> questions = screeningQuestionRepository.findByIsActiveTrueOrderByDisplayOrder();

        return questions.stream()
                .map(q -> QuestionResponse.builder()
                        .id(q.getId())
                        .questionText(q.getQuestionText())
                        .code(q.getCode())
                        .questionType(q.getQuestionType().name())
                        .category(q.getCategory())
                        .options(q.getOptions())
                        .displayOrder(q.getDisplayOrder())
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional
    public void bulkUpdateStatus(List<Long> questionIds, Boolean isActive, HttpServletRequest httpRequest) {
        checkAdminAccess(httpRequest);

        for (Long id : questionIds) {
            ScreeningQuestion question = screeningQuestionRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Question not found: " + id));

            boolean old = question.getIsActive();
            question.setIsActive(isActive);
            screeningQuestionRepository.save(question);
            auditService.logFieldChange("ScreeningQuestion", String.valueOf(id),
                    "isActive", String.valueOf(old), String.valueOf(isActive), httpRequest);
        }
    }

    private QuestionDetailResponse mapToDetailResponse(ScreeningQuestion question) {
        return QuestionDetailResponse.builder()
                .id(question.getId())
                .questionText(question.getQuestionText())
                .code(question.getCode())
                .questionType(question.getQuestionType().name())
                .category(question.getCategory())
                .options(question.getOptions())
                .displayOrder(question.getDisplayOrder())
                .isActive(question.getIsActive())
                .createdAt(question.getCreatedAt() != null ? question.getCreatedAt().toString() : null)
                .updatedAt(question.getUpdatedAt() != null ? question.getUpdatedAt().toString() : null)
                .build();
    }

    private void checkAdminAccess(HttpServletRequest httpRequest) {
        String token = extractToken(httpRequest);
        String role = jwtUtil.extractRole(token);

        if (!"ADMIN".equals(role)) {
            throw new RuntimeException("Access denied: Only admins can manage questions");
        }
    }

    private String extractToken(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        throw new RuntimeException("No authorization token provided");
    }
}
