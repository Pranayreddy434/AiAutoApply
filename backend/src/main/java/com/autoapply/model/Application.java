package com.autoapply.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "applications", uniqueConstraints = {
        @UniqueConstraint(columnNames = { "user_id", "job_id" })
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Application {

    @Id
    @UuidGenerator
    @Column(length = 36)
    private String id;

    // Store as String FKs to avoid lazy-loading issues — use repositories to fetch
    // related entities
    @Column(name = "user_id", nullable = false, length = 36)
    private String userId;

    @Column(name = "job_id", nullable = false, length = 36)
    private String jobId;

    // Denormalized snapshot fields for fast read on tracker page
    @Column(name = "job_title")
    private String jobTitle;

    private String company;

    @Column(name = "match_score")
    private Double matchScore;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private ApplicationStatus status = ApplicationStatus.PENDING;

    @Column(name = "applied_date")
    private LocalDateTime appliedDate;

    @Column(name = "cover_letter", columnDefinition = "TEXT")
    private String coverLetter;

    @Column(name = "optimized_resume_url")
    private String optimizedResumeUrl;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "interview_date")
    private LocalDateTime interviewDate;

    @Column(name = "auto_applied")
    @Builder.Default
    private Boolean autoApplied = false;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public enum ApplicationStatus {
        PENDING, APPLIED, FAILED, SKIPPED, INTERVIEW, OFFER, REJECTED, WITHDRAWN, AWAITING_APPROVAL
    }
}
