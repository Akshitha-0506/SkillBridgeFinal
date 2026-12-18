package com.portal.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "erp_integrations")
public class ErpIntegration {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "college_id", nullable = false) public College college;
    @Column(nullable = false, length = 120) public String providerName;
    @Column(nullable = false, length = 500) public String apiEndpoint;
    @Column(nullable = false, length = 20) public String schedule = "MANUAL";
    @Column(nullable = false) public boolean active = true;
    public Instant lastSyncAt;
    @Column(length = 40) public String lastStatus = "NOT_SYNCED";
    @Column(length = 1000) public String lastMessage;
}
