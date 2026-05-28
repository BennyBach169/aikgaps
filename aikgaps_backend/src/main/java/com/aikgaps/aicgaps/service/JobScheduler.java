package com.aikgaps.aicgaps.service;

import com.aikgaps.aicgaps.dto.ClassificationResult;
import com.aikgaps.aicgaps.model.CardDataDto;
import com.aikgaps.aicgaps.model.Concept;
import com.aikgaps.aicgaps.model.ProcessingJob;
import com.aikgaps.aicgaps.repository.ConceptRepository;
import com.aikgaps.aicgaps.repository.ProcessingJobRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.List;

@Service
public class JobScheduler {

    private static final Logger log = LoggerFactory.getLogger(JobScheduler.class);
    private static final int MAX_CLASSIFICATION_RETRIES = 2;
    private static final long RETRY_DELAY_MS = 5000;
    private static final int MAX_ENRICHMENT_FAILURES = 2;
    private static final String DEFAULT_REJECTION_REASON =
            "No technical or architectural developer concepts detected in the uploaded text.";

    private final ProcessingJobRepository jobRepository;
    private final ConceptRepository conceptRepository;
    private final AiService aiService;

    public JobScheduler(
            ProcessingJobRepository jobRepository,
            ConceptRepository conceptRepository,
            AiService aiService
    ) {
        this.jobRepository = jobRepository;
        this.conceptRepository = conceptRepository;
        this.aiService = aiService;
    }

    @Scheduled(fixedDelay = 15000)
    public void pollAndProcessJobs() {
        List<ProcessingJob> pendingJobs = jobRepository.findByStatus(ProcessingJob.JobStatus.RECEIVED);
        if (pendingJobs.isEmpty()) {
            return;
        }

        log.info("Found {} pending sync jobs. Processing...", pendingJobs.size());
        for (ProcessingJob job : pendingJobs) {
            try {
                processJob(job);
            } catch (Exception e) {
                log.error("Failed to process sync job {}: {}", job.getId(), e.getMessage(), e);
                markJobAsFailed(job, e.getMessage());
            }
        }
    }

    private void processJob(ProcessingJob job) {
        log.info("Starting processing for job {}", job.getId());

        // 1. Mark status as PROCESSING
        updateJobStatus(job, ProcessingJob.JobStatus.PROCESSING);

        // 2. Stage 1: Classification with retry
        String rawContent = job.getUpload().getRawContent();
        ClassificationResult classification = classifyWithRetry(rawContent);

        if (!classification.isValid()) {
            String rejectionReason = resolveRejectionReason(classification.getRejectionReason());
            log.warn("Job {} failed validation. Rejection Reason: {}", job.getId(), rejectionReason);
            job.setRejectionReason(rejectionReason);
            updateJobStatus(job, ProcessingJob.JobStatus.FAILED);
            return;
        }

        List<ClassificationResult.ConceptItem> conceptItems = classification.getConcepts();
        if (conceptItems == null || conceptItems.isEmpty()) {
            log.info("No concepts extracted for job {}. Completing job.", job.getId());
            job.setTotalConcepts(0);
            job.setProcessedConcepts(0);
            updateJobStatus(job, ProcessingJob.JobStatus.DONE);
            return;
        }

        // Save concepts in ACTIVE status but without enriched card data initially
        List<Concept> concepts = new ArrayList<>();
        for (ClassificationResult.ConceptItem item : conceptItems) {
            Concept.ConceptPriority priority;
            try {
                priority = Concept.ConceptPriority.valueOf(item.getPriority().toUpperCase());
            } catch (Exception e) {
                priority = Concept.ConceptPriority.LOW; // Default
            }

            Concept concept = new Concept(
                    job,
                    item.getTopic(),
                    priority,
                    item.getContextNotes()
            );
            concepts.add(concept);
        }
        conceptRepository.saveAll(concepts);

        // Update job progress counters
        job.setTotalConcepts(concepts.size());
        job.setProcessedConcepts(0);
        updateJobStatus(job, ProcessingJob.JobStatus.CLASSIFIED);

        // 3. Stage 2: Sequential Enrichment (tolerates individual failures)
        updateJobStatus(job, ProcessingJob.JobStatus.ENRICHING);
        log.info("Enriching {} concepts sequentially for job {}", concepts.size(), job.getId());
        int enrichmentFailures = 0;
        for (int i = 0; i < concepts.size(); i++) {
            Concept concept = concepts.get(i);
            log.info("Enriching concept: {} ({}/{})", concept.getTopic(), i + 1, concepts.size());

            try {
                // Rate-limit protection: 7 seconds between calls for free-tier (10 RPM = 1 every 6s)
                Thread.sleep(7000);

                CardDataDto enrichedCard = aiService.enrich(concept.getTopic(), concept.getContextNotes());
                concept.setCardData(enrichedCard);
                conceptRepository.save(concept);

                // Update job processed count
                job.setProcessedConcepts(i + 1);
                jobRepository.save(job);

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Enrichment thread interrupted", e);
            } catch (Exception e) {
                enrichmentFailures++;
                log.error("Failed to enrich concept '{}' ({} failures so far): {}", concept.getTopic(), enrichmentFailures, e.getMessage());
                if (enrichmentFailures > MAX_ENRICHMENT_FAILURES) {
                    throw new RuntimeException("Too many enrichment failures (" + enrichmentFailures + "). Last error on concept '" + concept.getTopic() + "': " + e.getMessage(), e);
                }
                // Skip this concept and continue with the rest
                log.warn("Skipping concept '{}' and continuing with remaining concepts.", concept.getTopic());
            }
        }

        // 4. Job Complete
        updateJobStatus(job, ProcessingJob.JobStatus.DONE);
        log.info("Successfully completed sync job {} ({} enrichment failures skipped)", job.getId(), enrichmentFailures);
    }

    private ClassificationResult classifyWithRetry(String rawContent) {
        Exception lastException = null;
        for (int attempt = 1; attempt <= MAX_CLASSIFICATION_RETRIES; attempt++) {
            try {
                return aiService.classify(rawContent);
            } catch (Exception e) {
                lastException = e;
                log.warn("Classification attempt {}/{} failed: {}", attempt, MAX_CLASSIFICATION_RETRIES, e.getMessage());
                if (attempt < MAX_CLASSIFICATION_RETRIES) {
                    try {
                        Thread.sleep(RETRY_DELAY_MS);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException("Classification retry interrupted", ie);
                    }
                }
            }
        }
        throw new RuntimeException("Classification failed after " + MAX_CLASSIFICATION_RETRIES + " attempts", lastException);
    }

    private void updateJobStatus(ProcessingJob job, ProcessingJob.JobStatus status) {
        job.setStatus(status);
        jobRepository.save(job);
    }

    private void markJobAsFailed(ProcessingJob job, String errorMsg) {
        try {
            String rejectionReason = errorMsg != null && !errorMsg.isBlank()
                    ? errorMsg
                    : "Unknown error occurred.";
            job.setStatus(ProcessingJob.JobStatus.FAILED);
            job.setRejectionReason(rejectionReason);
            jobRepository.save(job);
            log.error("Job {} marked as FAILED. Rejection Reason: {}", job.getId(), rejectionReason);
        } catch (Exception ex) {
            log.error("Failed to mark job {} as failed: {}", job.getId(), ex.getMessage());
        }
    }

    static String resolveRejectionReason(String rejectionReason) {
        return rejectionReason != null && !rejectionReason.isBlank()
                ? rejectionReason
                : DEFAULT_REJECTION_REASON;
    }
}
