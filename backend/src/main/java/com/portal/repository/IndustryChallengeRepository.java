package com.portal.repository;

import com.portal.entity.IndustryChallenge;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IndustryChallengeRepository extends JpaRepository<IndustryChallenge, Long> {
    List<IndustryChallenge> findAllByOrderByCreatedAtDesc();
    List<IndustryChallenge> findByCompany_IdOrderByCreatedAtDesc(Long companyId);
}
