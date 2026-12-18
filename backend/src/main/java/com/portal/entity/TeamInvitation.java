package com.portal.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "team_invitations")
public class TeamInvitation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "team_id", nullable = false) public ProjectTeam team;
    @ManyToOne(optional = false) @JoinColumn(name = "invitee_id", nullable = false) public Student invitee;
    @Column(nullable = false, length = 30) public String status = "PENDING"; // PENDING, ACCEPTED, REJECTED
    @Column(nullable = false) public Instant createdAt = Instant.now();
}
