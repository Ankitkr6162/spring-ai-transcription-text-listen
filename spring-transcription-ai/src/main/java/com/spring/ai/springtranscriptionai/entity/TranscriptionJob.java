package com.spring.ai.springtranscriptionai.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "transcription_jobs")
public class TranscriptionJob {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private JobStatus status;

    @Column(columnDefinition = "LONGTEXT")
    private String rawTranscription;

    @Column(columnDefinition = "LONGTEXT")
    private String refinedTranscription;

    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime completedAt;

    public enum JobStatus { PENDING, PROCESSING, COMPLETED, FAILED }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public JobStatus getStatus() {
        return status;
    }

    public void setStatus(JobStatus status) {
        this.status = status;
    }

    public String getRawTranscription() {
        return rawTranscription;
    }

    public void setRawTranscription(String rawTranscription) {
        this.rawTranscription = rawTranscription;
    }

    public String getRefinedTranscription() {
        return refinedTranscription;
    }

    public void setRefinedTranscription(String refinedTranscription) {
        this.refinedTranscription = refinedTranscription;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }
}
