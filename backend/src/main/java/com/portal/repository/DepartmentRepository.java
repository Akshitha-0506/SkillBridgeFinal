package com.portal.repository;

import com.portal.entity.Department;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepartmentRepository extends JpaRepository<Department, Long> {
    List<Department> findByCollege_Id(Long collegeId);
}
