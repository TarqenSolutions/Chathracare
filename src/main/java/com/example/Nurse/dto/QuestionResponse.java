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
public class QuestionResponse {
    private Long id;
    private String questionText;
    private String code;
    private String questionType; // "TEXT", "YES_NO", "NUMBER", "DROPDOWN"
    private String category;
    private List<String> options; // null for non-dropdown questions
    private Integer displayOrder;
}