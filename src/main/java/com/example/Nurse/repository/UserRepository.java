package com.example.Nurse.repository;

import com.example.Nurse.entity.Users;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<Users,Long> {
    Optional<Users>findByEmail(String email);
    Optional<Users>findByNurseId(Long nurseId);
    List<Users> findAllByNurseIdIn(List<Long> nurseIds);
}
