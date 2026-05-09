package com.example.Nurse.repository;

import com.example.Nurse.entity.School;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SchoolRepository extends JpaRepository<School,Long> {
    Optional<School> findByGovtRegId(String govtRegId);
    Optional<School> findByName (String name);
}
