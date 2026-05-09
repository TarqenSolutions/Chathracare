package com.example.Nurse.repository;

import com.example.Nurse.entity.MedicalHistory;
import com.example.Nurse.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

@Repository
public interface MedicalHistoryRepo extends JpaRepository<MedicalHistory,Long> {
    @Query("SELECT mh FROM MedicalHistory mh LEFT JOIN FETCH mh.student s WHERE mh.student.id = :studentId ORDER BY mh.archivedAt DESC")
    List<MedicalHistory> findHistoryByStudentId(@Param("studentId") Long studentId);
    
    List<MedicalHistory> findByStudentOrderByScreeningDateDesc(Student student);
    List<MedicalHistory> findByStudentIdOrderByScreeningDateDesc(Long studentId);
}
