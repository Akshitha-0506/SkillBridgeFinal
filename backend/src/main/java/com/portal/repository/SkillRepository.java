package com.portal.repository;

import com.portal.entity.Skill;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SkillRepository extends JpaRepository<Skill, Long> {
    Optional<Skill> findByNameIgnoreCaseAndCategoryIgnoreCase(String name, String category);
}
