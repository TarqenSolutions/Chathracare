package com.example.Nurse.repository;

import com.example.Nurse.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentRepository extends JpaRepository<Student, Long>, JpaSpecificationExecutor<Student> {
    @Query("SELECT s FROM Student s WHERE TRIM(s.phone) = TRIM(:phone)")
    List<Student> findByPhone(@Param("phone") String phone);

    // Find by student_school_id (for student login)
    Optional<Student> findByStudentSchoolId(String studentSchoolId);

    @Query("""
            SELECT s FROM Student s
            WHERE s.dob = :dob
              AND (
                (TRIM(:phone) <> '' AND TRIM(s.phone) = TRIM(:phone))
                OR (LOWER(TRIM(s.name)) LIKE LOWER(CONCAT('%', TRIM(:name), '%')))
                OR (LOWER(TRIM(:name)) LIKE LOWER(CONCAT('%', TRIM(s.name), '%')))
              )
            """)
    List<Student> findMatchingStudents(
            @Param("name") String name,
            @Param("phone") String phone,
            @Param("dob") java.time.LocalDate dob);
}
