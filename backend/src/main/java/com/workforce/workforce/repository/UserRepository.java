package com.workforce.workforce.repository;

import com.workforce.workforce.entity.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByEmail(String email);

    List<AppUser> findByEmployeeId(Long employeeId);

    void deleteByEmployeeId(Long employeeId);
}
