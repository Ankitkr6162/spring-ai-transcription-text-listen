package com.spring.ai.springtranscriptionai.controller;


import com.spring.ai.springtranscriptionai.entity.TranscriptionJob;
import com.spring.ai.springtranscriptionai.service.TranscriptionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.Map;

@RestController
@CrossOrigin("http://localhost:4200/")
@RequestMapping("/api/v1/transcribe")
public class TranscriptionController {

    private final TranscriptionService transcriptionService;

    public TranscriptionController(TranscriptionService transcriptionService) {
        this.transcriptionService = transcriptionService;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> uploadAudio(@RequestParam("file") MultipartFile file) {
        try {
            // Save upload temporarily to disk to prevent JVM memory exhaustion
            File tempFile = File.createTempFile("upload-", file.getOriginalFilename());
            file.transferTo(tempFile);

            // Initialize job tracking inside MySQL
            TranscriptionJob job = transcriptionService.initializeJob();

            // Trigger asynchronous background execution
            transcriptionService.processAudioAsync(job.getId(), tempFile);

            return ResponseEntity.ok(Map.of(
                    "jobId", job.getId(),
                    "status", job.getStatus(),
                    "message", "File upload successful. Processing started in background."
            ));
        } catch (IOException e) {
            return ResponseEntity.internalServerError().body(Map.of("error", "File upload failed: " + e.getMessage()));
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<TranscriptionJob> getJobStatus(@PathVariable Long id) {
        return transcriptionService.getJob(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
