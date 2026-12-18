package com.portal.repository;

import com.portal.entity.ErpIntegration;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ErpIntegrationRepository extends JpaRepository<ErpIntegration, Long> {
    List<ErpIntegration> findByCollege_Id(Long collegeId);
    List<ErpIntegration> findByActiveTrue();
}
