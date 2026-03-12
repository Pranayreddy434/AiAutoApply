package com.autoapply.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "users", uniqueConstraints = {
        @UniqueConstraint(columnNames = "email")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @UuidGenerator
    @Column(length = 36)
    private String id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(name = "resume_url")
    private String resumeUrl;

    @Column(name = "resume_text", columnDefinition = "TEXT")
    private String resumeText;

    @Column(columnDefinition = "TEXT")
    private String skills;

    @Column(columnDefinition = "TEXT")
    private String experience;

    @Column(name = "job_titles", columnDefinition = "TEXT")
    private String jobTitles;

    @Column(columnDefinition = "TEXT")
    private String technologies;

    @Column(name = "years_of_experience")
    private Integer yearsOfExperience;

    @Column(name = "phone_number")
    private String phoneNumber;

    @Column(columnDefinition = "TEXT")
    private String location;

    @Column(name = "linkedin_url")
    private String linkedinUrl;

    @Column(name = "github_url")
    private String githubUrl;

    @Column(name = "portfolio_url")
    private String portfolioUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private Role role = Role.USER;

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;

    @Column(name = "email_verified")
    @Builder.Default
    private Boolean emailVerified = false;

    @Column(name = "auto_apply_enabled")
    @Builder.Default
    private Boolean autoApplyEnabled = false;

    @Column(name = "daily_apply_limit")
    @Builder.Default
    private Integer dailyApplyLimit = 10;

    // Naukri platform credentials (Base64 encoded for basic obfuscation)
    @Column(name = "naukri_email")
    private String naukriEmail;

    @Column(name = "naukri_password")
    private String naukriPassword;

    @Column(name = "naukri_connected")
    @Builder.Default
    private Boolean naukriConnected = false;

    // LinkedIn credentials
    @Column(name = "linkedin_email")
    private String linkedinEmail;

    @Column(name = "linkedin_password")
    private String linkedinPassword;

    @Column(name = "linkedin_connected")
    @Builder.Default
    private Boolean linkedinConnected = false;

    // Indeed credentials
    @Column(name = "indeed_email")
    private String indeedEmail;

    @Column(name = "indeed_password")
    private String indeedPassword;

    @Column(name = "indeed_connected")
    @Builder.Default
    private Boolean indeedConnected = false;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public enum Role {
        USER, ADMIN
    }
}
