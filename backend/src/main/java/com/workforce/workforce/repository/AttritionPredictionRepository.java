package com.workforce.workforce.repository;

import com.workforce.workforce.entity.AttritionPrediction;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttritionPredictionRepository extends JpaRepository<AttritionPrediction, Long> {

    void deleteByEmployeeId(Long employeeId);
}
