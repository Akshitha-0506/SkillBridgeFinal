package com.portal.repository;

import com.portal.entity.Certification;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CertificationRepository extends JpaRepository<Certification, Long> {
    List<Certification> findByStudent_IdOrderByIssuedOnDesc(Long studentId);
}
