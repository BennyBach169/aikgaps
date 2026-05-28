package com.aikgaps.aicgaps.controller;

import com.aikgaps.aicgaps.model.ProcessingJob;
import com.aikgaps.aicgaps.model.User;
import com.aikgaps.aicgaps.repository.ProcessingJobRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final ProcessingJobRepository jobRepository;

    public JobController(ProcessingJobRepository jobRepository) {
        this.jobRepository = jobRepository;
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getJobStatus(
            @PathVariable("id") UUID id,
            @AuthenticationPrincipal User user
    ) {
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Authentication required");
        }

        ProcessingJob job = jobRepository.findByIdAndUserId(id, user.getId()).orElse(null);
        if (job == null) {
            if (jobRepository.existsById(id)) {
                // The job exists, but it belongs to another user.
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Access denied for this job");
            }
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(Map.of(
                "jobId", job.getId().toString(),
                "status", job.getStatus().name(),
                "totalConcepts", job.getTotalConcepts(),
                "processedConcepts", job.getProcessedConcepts(),
                "rejectionReason", job.getRejectionReason() != null ? job.getRejectionReason() : ""
        ));
    }
}
