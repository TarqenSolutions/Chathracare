package com.example.Nurse.repository;

import com.example.Nurse.entity.Enrollment;
import com.example.Nurse.entity.School;
import com.example.Nurse.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

  Optional<Enrollment> findByStudentAndIsActiveTrue(Student student);

  @Query("""
      SELECT e FROM Enrollment e
      JOIN FETCH e.student
      WHERE e.school.id = :schoolId
        AND e.isActive = true
      """)
  List<Enrollment> findActiveEnrollmentsWithStudents(@Param("schoolId") Long schoolId);

  long countBySchool(School school);

  long countBySchoolAndIsActiveTrue(School school);

  Optional<Enrollment> findTopByStudentOrderByStartDateDesc(Student student);
}