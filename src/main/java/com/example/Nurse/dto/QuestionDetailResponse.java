package com.example.Nurse.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuestionDetailResponse {
    private Long id;
    private String questionText;
    private String code;
    private String questionType;
    private String category;
    private List<String> options;
    private Integer displayOrder;
    private Boolean isActive;
    private String createdAt;
    private String updatedAt;
}