package com.autoapply.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.LocalDateTime;

@Entity
@Table(name = "jobs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Job {

    @Id
    @UuidGenerator
    @Column(length = 36)
    private String id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String company;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "required_skills", columnDefinition = "TEXT")
    private String requiredSkills;

    @Column(name = "job_url", nullable = false, unique = true)
    private String jobUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private JobSource source;

    private String location;

    @Column(name = "salary_range")
    private String salaryRange;

    @Column(name = "experience_required")
    private String experienceRequired;

    @Column(name = "employment_type")
    private String employmentType;

    @Column(name = "is_remote")
    @Builder.Default
    private Boolean isRemote = false;

    @Column(name = "company_logo_url")
    private String companyLogoUrl;

    @Column(name = "posted_date")
    private LocalDateTime postedDate;

    @Column(name = "posted_time_text")
    private String postedTimeText;

    @Column(name = "expiry_date")
    private LocalDateTime expiryDate;

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;

    @Column(name = "application_form_type")
    private String applicationFormType;

    @Column(name = "fake_score")
    @Builder.Default
    private Integer fakeScore = 0;

    @Column(name = "match_score")
    @Builder.Default
    private Double matchScore = 0.0;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    public enum JobSource {
        LINKEDIN, INDEED, NAUKRI, ADZUNA, GLASSDOOR, COMPANY_CAREER, MANUAL
    }
}
