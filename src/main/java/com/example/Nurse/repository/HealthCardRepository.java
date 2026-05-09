package com.example.Nurse.repository;

import com.example.Nurse.entity.HealthCard;
import com.example.Nurse.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface HealthCardRepository extends JpaRepository<HealthCard, Long> {

    // Find by student
    Optional<HealthCard> findByStudent(Student student);

    // Find by QR code data (for scanning)
    Optional<HealthCard> findByQrCodeData(String qrCodeData);

    // Find by card number
    Optional<HealthCard> findByCardNumber(String cardNumber);

    // Check if student has active card
    Optional<HealthCard> findByStudentAndIsActiveTrue(Student student);
}