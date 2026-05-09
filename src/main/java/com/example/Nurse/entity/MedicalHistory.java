package com.example.Nurse.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "medical_history", indexes = {
        @Index(name = "idx_medical_history_student", columnList = "student_id")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MedicalHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "student_id")
    @JsonBackReference
    private Student student;

    // Physical measurements
    private Double height;
    private Double weight;

    @Column(name = "blood_pressure")
    private String bloodPressure;

    @Column(name = "heart_rate")
    private Integer heartRate;

    private Double temperature;

    @Column(name = "blood_group")
    private String bloodGroup;

    // JSONB column using native Hibernate support
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "responses", columnDefinition = "jsonb")
    @Builder.Default
    private List<HealthRecords.ScreeningResponse> responses = new ArrayList<>();

    @Column(name = "screening_date")
    private LocalDate screeningDate;

    @Column(name = "recorded_by_nurse_id")
    private Long recordedByNurseId;

    @Column(name = "archived_at")
    private LocalDateTime archivedAt;

    @Column(name = "original_health_record_id")
    private Long originalHealthRecordId;
}