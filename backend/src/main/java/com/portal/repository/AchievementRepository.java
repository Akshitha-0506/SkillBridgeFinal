package com.portal.repository;

import com.portal.entity.Achievement;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AchievementRepository extends JpaRepository<Achievement, Long> {
    List<Achievement> findByStudent_IdOrderByAchievedOnDesc(Long studentId);
}
