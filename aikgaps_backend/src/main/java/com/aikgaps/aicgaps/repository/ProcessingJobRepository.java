package com.aikgaps.aicgaps.repository;

import com.aikgaps.aicgaps.model.ProcessingJob;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProcessingJobRepository extends JpaRepository<ProcessingJob, UUID> {
    @EntityGraph(attributePaths = "upload")
    List<ProcessingJob> findByStatus(ProcessingJob.JobStatus status);

    @Query("""
            SELECT j FROM ProcessingJob j
            JOIN FETCH j.upload u
            WHERE j.id = :id AND u.user.id = :userId
            """)
    Optional<ProcessingJob> findByIdAndUserId(@Param("id") UUID id, @Param("userId") UUID userId);
}
