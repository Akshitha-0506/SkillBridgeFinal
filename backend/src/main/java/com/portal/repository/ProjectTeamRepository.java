package com.portal.repository;

import com.portal.entity.ProjectTeam;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectTeamRepository extends JpaRepository<ProjectTeam, Long> {
    List<ProjectTeam> findByLeader_IdOrderByCreatedAtDesc(Long leaderId);
}
