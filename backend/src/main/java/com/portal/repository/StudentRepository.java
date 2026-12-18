package com.portal.repository;

import com.portal.entity.Student;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByUser_Id(Long userId);
    Optional<Student> findByPassportToken(String passportToken);
    List<Student> findByCollegeNameContainingIgnoreCase(String collegeName);
    boolean existsByRollNumberIgnoreCase(String rollNumber);
}
