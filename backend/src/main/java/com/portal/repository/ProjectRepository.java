package com.portal.repository;

import com.portal.entity.Project;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectRepository extends JpaRepository<Project, Long> {
    List<Project> findByStudent_IdOrderByCompletedOnDesc(Long studentId);
}
