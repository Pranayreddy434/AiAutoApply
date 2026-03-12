package com.autoapply.service;

import com.autoapply.model.*;
import com.autoapply.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class AutoApplyOrchestratorService {

    private final JobAutomationService jobAutomationService;
    private final JobRepository jobRepository;
    private final ApplicationRepository applicationRepository;
    private final UserRepository userRepository;
    private final AiService aiService;
    private final AdzunaSearchService adzunaSearchService;

    /**
     * Orchestrates real-time job search and auto-apply for a user.
     */
    @Async("automationExecutor")
    @Transactional
    public void orchestrateSearchAndApply(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found: " + userId));

        log.info("Starting orchestrated search and apply for user: {}", user.getEmail());

        // 1. Perform official real-time search through Adzuna
        String location = user.getLocation() != null && !user.getLocation().isBlank() ? user.getLocation() : "India";

        adzunaSearchService.searchAndSaveJobs(
                userId,
                user.getSkills(),
                location,
                user.getJobTitles(),
                user.getYearsOfExperience());

        // Keep the job board focused on fresh jobs.
        LocalDateTime staleCutoff = LocalDateTime.now().minusDays(3);
        jobRepository.deactivateJobsPostedBefore(staleCutoff);

        // 2. Fetch recent jobs
        LocalDateTime recentCutoff = LocalDateTime.now().minusDays(2);
        List<Job> recentJobs = jobRepository.findByIsActiveTrueAndPostedDateAfterOrderByPostedDateDesc(recentCutoff);
        log.info("Finished search. Processing {} recent jobs for auto-apply", recentJobs.size());

        // 3. Filter and Apply
        int appliedCount = 0;
        for (Job job : recentJobs) {
            if (appliedCount >= 10) break; // Limit per run

            if (applicationRepository.existsByUserIdAndJobId(userId, job.getId())) {
                continue;
            }

            if (job.getSource() != Job.JobSource.NAUKRI
                    && job.getSource() != Job.JobSource.LINKEDIN
                    && job.getSource() != Job.JobSource.INDEED) {
                continue;
            }

            double matchScore = calculateMatchScore(user, job);
            if (matchScore >= 70.0) {
                log.info("Job Match ({}%) found for user {}: {}. Mark as AWAITING_APPROVAL.", matchScore, user.getName(), job.getTitle());
                Application application = buildApplication(user, job);
                application.setStatus(Application.ApplicationStatus.AWAITING_APPROVAL);
                applicationRepository.save(application);
                appliedCount++;
            }
        }
    }

    public Map<String, Object> autoApplyToJob(String userId, String jobId, Map<String, String> answers) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new RuntimeException("Job not found"));

        List<Application> apps = applicationRepository.findByUserIdAndJobIdList(userId, jobId);
        Application application;
        if (!apps.isEmpty()) {
            application = apps.get(0);
        } else {
            application = applicationRepository.save(buildApplication(user, job));
        }

        if (application.getStatus() == Application.ApplicationStatus.APPLIED) {
            return Map.of(
                    "status", "ALREADY_APPLIED_OR_EXPIRED",
                    "message", "You already applied to this job.",
                    "applicationId", application.getId());
        }

        // Trigger the actual automation
        Map<String, Object> result = new HashMap<>(jobAutomationService.apply(userId, jobId, answers));
        updateApplicationWithResult(application, result);
        
        applicationRepository.save(application);
        result.put("applicationId", application.getId());
        return result;
    }

    private void updateApplicationWithResult(Application app, Map<String, Object> result) {
        String status = String.valueOf(result.getOrDefault("status", "ERROR"));
        String message = String.valueOf(result.getOrDefault("message", ""));

        switch (status) {
            case "SUCCESS" -> {
                app.setStatus(Application.ApplicationStatus.APPLIED);
                app.setAppliedDate(LocalDateTime.now());
                app.setAutoApplied(true);
                app.setErrorMessage(null);
            }
            case "QUESTIONS_REQUIRED" -> {
                app.setStatus(Application.ApplicationStatus.PENDING);
                app.setErrorMessage("Additional questions required");
            }
            case "EXTERNAL_APPLY" -> {
                app.setStatus(Application.ApplicationStatus.SKIPPED);
                app.setErrorMessage("Redirected to company site");
            }
            case "ALREADY_APPLIED_OR_EXPIRED" -> {
                app.setStatus(Application.ApplicationStatus.SKIPPED);
                app.setErrorMessage("Already applied or expired");
            }
            default -> {
                app.setStatus(Application.ApplicationStatus.FAILED);
                app.setErrorMessage(message);
            }
        }
    }

    private double calculateMatchScore(User user, Job job) {
        try {
            return aiService.calculateMatchScore(
                    user.getSkills(), user.getResumeText(),
                    job.getDescription(), job.getRequiredSkills());
        } catch (Exception e) {
            log.warn("Matching failed: {}", e.getMessage());
            return 0.0;
        }
    }

    private Application buildApplication(User user, Job job) {
        double matchScore = calculateMatchScore(user, job);
        return Application.builder()
                .userId(user.getId())
                .jobId(job.getId())
                .jobTitle(job.getTitle())
                .company(job.getCompany())
                .matchScore(Math.round(matchScore * 10.0) / 10.0)
                .status(Application.ApplicationStatus.PENDING)
                .autoApplied(false)
                .createdAt(LocalDateTime.now())
                .build();
    }
}
