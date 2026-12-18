package com.portal.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "data_import_logs")
public class DataImportLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "user_id", nullable = false) public User uploadedBy;
    @Column(length = 160) public String collegeName;
    @Column(nullable = false, length = 180) public String fileName;
    @Column(nullable = false, length = 20) public String fileType;
    @Column(nullable = false) public Integer totalRows = 0;
    @Column(nullable = false) public Integer importedCount = 0;
    @Column(nullable = false) public Integer duplicateCount = 0;
    @Column(nullable = false) public Integer errorCount = 0;
    @Column(length = 3000) public String reportSummary;
    @Column(nullable = false) public Instant importedAt = Instant.now();
}
