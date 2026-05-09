package com.example.Nurse.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "screening_questions")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ScreeningQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "question_text", nullable = false, columnDefinition = "TEXT")
    private String questionText;

    @Column(unique = true, nullable = false, length = 50)
    private String code; // e.g., "ALLERGIES", "CHRONIC_DISEASES"

    @Column(length = 100)
    private String category;

    @Column(name = "question_type", nullable = false, length = 50)
    @Enumerated(EnumType.STRING)
    private QuestionType questionType;

    // JSONB column using native Hibernate support
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<String> options; // For dropdown questions

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;

    @Column(name = "display_order")
    @Builder.Default
    private Integer displayOrder = 0;


    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public enum QuestionType {
        TEXT, // Free text input
        YES_NO, // Boolean question
        NUMBER, // Numeric input
        DROPDOWN, // Select from options
        MULTILINE // Long text area
    }
}