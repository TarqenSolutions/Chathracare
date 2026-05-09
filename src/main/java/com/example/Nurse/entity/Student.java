package com.example.Nurse.entity;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDate;
import java.time.LocalDateTime;
import jakarta.persistence.Transient;

@Entity
@Table(name = "students", indexes = {
    @Index(name = "idx_student_school_id", columnList = "student_school_id", unique = true),
    @Index(name = "idx_student_phone", columnList = "phone"),
    @Index(name = "idx_student_dob", columnList = "dob")
})
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Student {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    @Column(nullable = true)
    private String phone;

    private LocalDate dob;

    private String bloodGroup;
    @Column(name = "parent_name")
    private String parent_name;

    private String address;

    @Column(name = "class")
    private String studentClass;

    private String section;

    @Column(name = "student_school_id", unique = true)
    private String studentSchoolId;

    private Integer age;

    private String gender;

    @Column(name = "health_status", length = 20)
    private String healthStatus = "HEALTHY";

    @Transient
    private String schoolName;

    @OneToOne(mappedBy = "student", cascade = CascadeType.ALL)
    @JsonManagedReference
    private HealthRecords healthRecord;

    @CreatedBy
    @Column(name = "created_by", updatable = false, length = 150)
    private String createdBy;

    @LastModifiedBy
    @Column(name = "last_modified_by", length = 150)
    private String lastModifiedBy;

    @CreatedDate
    @Column(name = "created_date", updatable = false)
    private LocalDateTime createdDate;

    @LastModifiedDate
    @Column(name = "last_modified_date")
    private LocalDateTime lastModifiedDate;

    @PrePersist
    @PreUpdate
    public void calculateAge() {
        if (this.dob != null) {
            this.age = LocalDate.now().getYear() - this.dob.getYear();
        }
    }
}