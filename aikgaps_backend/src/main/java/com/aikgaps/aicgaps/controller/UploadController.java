package com.aikgaps.aicgaps.controller;

import com.aikgaps.aicgaps.model.ProcessingJob;
import com.aikgaps.aicgaps.model.Upload;
import com.aikgaps.aicgaps.model.User;
import com.aikgaps.aicgaps.repository.ProcessingJobRepository;
import com.aikgaps.aicgaps.repository.UploadRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
@RequestMapping("/api/uploads")
public class UploadController {

    private final UploadRepository uploadRepository;
    private final ProcessingJobRepository jobRepository;

    public UploadController(UploadRepository uploadRepository, ProcessingJobRepository jobRepository) {
        this.uploadRepository = uploadRepository;
        this.jobRepository = jobRepository;
    }

    @PostMapping("/text")
    public ResponseEntity<?> uploadText(
            @RequestBody Map<String, String> payload,
            @AuthenticationPrincipal User user
    ) {
        String content = payload.get("content");
        if (content == null || content.trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Content cannot be empty");
        }

        ProcessingJob job = saveUploadAndQueueJob(content, user);
        return ResponseEntity.ok(Map.of(
                "jobId", job.getId().toString(),
                "status", job.getStatus().name()
        ));
    }

    @PostMapping("/file")
    public ResponseEntity<?> uploadFile(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal User user
    ) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body("Uploaded file is empty");
        }

        try {
            String content = new String(file.getBytes(), StandardCharsets.UTF_8);
            ProcessingJob job = saveUploadAndQueueJob(content, user);
            return ResponseEntity.ok(Map.of(
                    "jobId", job.getId().toString(),
                    "status", job.getStatus().name()
            ));
        } catch (IOException e) {
            return ResponseEntity.internalServerError().body("Failed to read uploaded file: " + e.getMessage());
        }
    }

    private ProcessingJob saveUploadAndQueueJob(String content, User user) {
        Upload upload = new Upload(user, content);
        uploadRepository.save(upload);

        ProcessingJob job = new ProcessingJob(upload);
        return jobRepository.save(job);
    }
}
