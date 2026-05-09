package com.example.Nurse.repository;

import com.example.Nurse.entity.ScreeningQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ScreeningQuestionRepository extends JpaRepository<ScreeningQuestion, Long> {

    // Get all active questions ordered by display_order
    List<ScreeningQuestion> findByIsActiveTrueOrderByDisplayOrder();

    // Get all questions ordered by display_order
    List<ScreeningQuestion> findAllByOrderByDisplayOrderAsc();

    // Find by code
    ScreeningQuestion findByCode(String code);
}