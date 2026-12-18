package com.portal.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "project_teams")
public class ProjectTeam {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "leader_id", nullable = false) public Student leader;
    @Column(nullable = false, length = 120) public String teamName;
    @Column(nullable = false, length = 200) public String projectTopic;
    @Column(length = 300) public String neededRoles;
    @Column(nullable = false) public Instant createdAt = Instant.now();
}
