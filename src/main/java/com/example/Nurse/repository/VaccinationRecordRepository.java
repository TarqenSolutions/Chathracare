package com.example.Nurse.repository;

import com.example.Nurse.entity.VaccinationRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface VaccinationRecordRepository extends JpaRepository<VaccinationRecord, Long> {
    List<VaccinationRecord> findByStudent_Id(Long studentId);
    Optional<VaccinationRecord> findByStudent_IdAndVaccineName(Long studentId, String vaccineName);
}
