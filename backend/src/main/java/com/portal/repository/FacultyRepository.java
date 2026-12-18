package com.portal.repository;

import com.portal.entity.Faculty;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FacultyRepository extends JpaRepository<Faculty, Long> {
    List<Faculty> findByCollege_IdOrderByNameAsc(Long collegeId);
    long countByCollege_Id(Long collegeId);
}
