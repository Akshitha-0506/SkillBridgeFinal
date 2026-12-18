package com.portal.repository;

import com.portal.entity.College;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CollegeRepository extends JpaRepository<College, Long> {
    Optional<College> findByUser_Id(Long userId);
    boolean existsByCollegeIdIgnoreCase(String collegeId);
}
