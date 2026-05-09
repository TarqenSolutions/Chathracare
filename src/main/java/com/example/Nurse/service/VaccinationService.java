package com.example.Nurse.service;

import com.example.Nurse.entity.Student;
import com.example.Nurse.entity.VaccinationRecord;
import com.example.Nurse.repository.StudentRepository;
import com.example.Nurse.repository.VaccinationRecordRepository;
import com.example.Nurse.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class VaccinationService {
    private final VaccinationRecordRepository vaccinationRecordRepository;
    private final StudentRepository studentRepository;

    public List<VaccinationRecord> getRecordsByStudent(Long studentId) {
        return vaccinationRecordRepository.findByStudent_Id(studentId);
    }

    @Transactional
    public VaccinationRecord saveOrUpdateRecord(Long studentId, VaccinationRecord recordRequest) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        Optional<VaccinationRecord> existing = vaccinationRecordRepository
                .findByStudent_IdAndVaccineName(studentId, recordRequest.getVaccineName());

        if (existing.isPresent()) {
            VaccinationRecord record = existing.get();
            record.setStatus(recordRequest.getStatus());
            record.setVaccinationDate(recordRequest.getVaccinationDate());
            record.setAgeGroup(recordRequest.getAgeGroup());
            record.setBatchNo(recordRequest.getBatchNo());
            record.setProvider(recordRequest.getProvider());
            record.setRemarks(recordRequest.getRemarks());
            return vaccinationRecordRepository.save(record);
        } else {
            recordRequest.setStudent(student);
            return vaccinationRecordRepository.save(recordRequest);
        }
    }
}
