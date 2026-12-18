package com.portal.repository;

import com.portal.entity.TrackedExternalJob;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrackedExternalJobRepository extends JpaRepository<TrackedExternalJob, Long> {
    List<TrackedExternalJob> findByStudent_IdOrderByTrackedAtDesc(Long studentId);
    Optional<TrackedExternalJob> findByStudent_IdAndExternalId(Long studentId, String externalId);
}
