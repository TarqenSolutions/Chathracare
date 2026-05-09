package com.example.Nurse.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReorderQuestionsRequest {
    private List<QuestionOrder> questions;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class QuestionOrder {
        private Long id;
        private Integer displayOrder;
    }
}