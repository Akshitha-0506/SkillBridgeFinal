package com.portal.repository;

import com.portal.entity.DataImportLog;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DataImportLogRepository extends JpaRepository<DataImportLog, Long> {
    List<DataImportLog> findTop20ByOrderByImportedAtDesc();
}
