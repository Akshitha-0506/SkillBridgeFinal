package com.portal.repository;

import com.portal.entity.TeamInvitation;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TeamInvitationRepository extends JpaRepository<TeamInvitation, Long> {
    List<TeamInvitation> findByInvitee_IdOrderByCreatedAtDesc(Long inviteeId);
    List<TeamInvitation> findByTeam_Id(Long teamId);
    Optional<TeamInvitation> findByTeam_IdAndInvitee_Id(Long teamId, Long inviteeId);
}
