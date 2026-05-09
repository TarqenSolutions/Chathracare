package com.example.Nurse.repository;

import com.example.Nurse.entity.HealthRecords;
import com.example.Nurse.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface HealthRecordsRepo extends JpaRepository<HealthRecords, Long> {
  Optional<HealthRecords> findByStudent(Student student);

  Optional<HealthRecords> findByStudentId(Long studentId);

  @Query("""
      SELECT hr FROM HealthRecords hr
      JOIN FETCH hr.student s
      JOIN Enrollment e ON e.student = s
      WHERE e.school.id = :schoolId
        AND e.isActive = true
      """)
  List<HealthRecords> findLatestBySchool(@Param("schoolId") Long schoolId);

  @Query("""
      SELECT COUNT(hr) FROM HealthRecords hr
      JOIN hr.student s
      JOIN Enrollment e ON e.student = s
      WHERE e.school.id IN :schoolIds
        AND e.isActive = true
        AND hr.lastScreeningDate = :date
      """)
  long countBySchoolsAndDate(@Param("schoolIds") Collection<Long> schoolIds, @Param("date") LocalDate date);
}