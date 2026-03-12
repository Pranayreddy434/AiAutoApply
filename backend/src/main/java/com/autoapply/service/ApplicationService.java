package com.autoapply.service;

import com.autoapply.dto.*;
import com.autoapply.exception.*;
import com.autoapply.model.*;
import com.autoapply.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final JobRepository jobRepository;
    private final UserRepository userRepository;
    private final AiService aiService;
    private final AutomationService automationService;
    private final AutoApplyOrchestratorService autoApplyOrchestratorService;

    public Page<ApplicationDto> getUserApplications(String userId, int page, int size, String status) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Application> apps;

        if (status != null && !status.isBlank()) {
            Application.ApplicationStatus appStatus = Application.ApplicationStatus.valueOf(status.toUpperCase());
            List<Application> list = applicationRepository.findByUserIdAndStatus(userId, appStatus);
            apps = new PageImpl<>(list, pageable, list.size());
        } else {
            apps = applicationRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
        }

        return apps.map(ApplicationDto::fromApplication);
    }

    public ApplicationDto getApplicationById(String appId, String userId) {
        Application app = applicationRepository.findById(appId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        if (!app.getUserId().equals(userId)) {
            throw new ForbiddenException("Access denied");
        }
        return ApplicationDto.fromApplication(app);
    }

    public ApplicationDto createApplication(String userId, String jobId, boolean generateCoverLetter) {
        Optional<Application> existing = applicationRepository.findByUserIdAndJobId(userId, jobId);
        if (existing.isPresent()) {
            log.info("Application already exists for user={} job={}, returning existing record.", userId, jobId);
            return ApplicationDto.fromApplication(existing.get());
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));

        double matchScore = safeCalculateMatchScore(user, job);

        String coverLetter = null;
        if (generateCoverLetter && user.getSkills() != null) {
            coverLetter = aiService.generateCoverLetter(
                    user.getName(), user.getSkills(), user.getExperience(),
                    job.getTitle(), job.getCompany(), job.getDescription());
        }

        Application application = Application.builder()
                .userId(userId)
                .jobId(jobId)
                .jobTitle(job.getTitle())
                .company(job.getCompany())
                .matchScore(Math.round(matchScore * 10.0) / 10.0)
                .status(Application.ApplicationStatus.PENDING)
                .coverLetter(coverLetter)
                .autoApplied(false)
                .build();

        Application saved = applicationRepository.save(application);
        log.info("Application created: user={}, job={}, score={}", userId, jobId, matchScore);
        return ApplicationDto.fromApplication(saved);
    }

    public Map<String, Object> autoApplyToJob(String userId, String jobId) {
        return autoApplyToJob(userId, jobId, Map.of());
    }

    public Map<String, Object> autoApplyToJob(String userId, String jobId, Map<String, String> answers) {
        return autoApplyOrchestratorService.autoApplyToJob(userId, jobId, answers);
    }

    @Async("automationExecutor")
    public void autoApply(String applicationId) {
        Application app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));

        try {
            app.setStatus(Application.ApplicationStatus.PENDING);
            applicationRepository.save(app);

            boolean success = automationService.applyToJob(app);

            if (success) {
                app.setStatus(Application.ApplicationStatus.APPLIED);
                app.setAppliedDate(LocalDateTime.now());
                app.setAutoApplied(true);
            } else {
                app.setStatus(Application.ApplicationStatus.PENDING);
                app.setErrorMessage("Auto-apply failed - manual application required");
            }
        } catch (Exception e) {
            log.error("Auto-apply error for application {}: {}", applicationId, e.getMessage());
            app.setErrorMessage(e.getMessage());
        }

        applicationRepository.save(app);
    }

    public ApplicationDto updateApplicationStatus(String appId, String userId, Application.ApplicationStatus status,
            String notes) {
        Application app = applicationRepository.findById(appId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        if (!app.getUserId().equals(userId)) {
            throw new ForbiddenException("Access denied");
        }

        app.setStatus(status);
        if (notes != null)
            app.setNotes(notes);
        if (status == Application.ApplicationStatus.APPLIED && app.getAppliedDate() == null) {
            app.setAppliedDate(LocalDateTime.now());
        }

        return ApplicationDto.fromApplication(applicationRepository.save(app));
    }

    public void deleteApplication(String appId, String userId) {
        Application app = applicationRepository.findById(appId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        if (!app.getUserId().equals(userId)) {
            throw new ForbiddenException("Access denied");
        }
        applicationRepository.delete(app);
    }

    public String generateCoverLetter(String userId, String jobId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));

        if (user.getSkills() == null || user.getSkills().isBlank()) {
            throw new BadRequestException("Please upload your resume first");
        }

        return aiService.generateCoverLetter(
                user.getName(), user.getSkills(), user.getExperience(),
                job.getTitle(), job.getCompany(), job.getDescription());
    }

    private Application buildApplication(User user, Job job) {
        double matchScore = safeCalculateMatchScore(user, job);

        return Application.builder()
                .userId(user.getId())
                .jobId(job.getId())
                .jobTitle(job.getTitle())
                .company(job.getCompany())
                .matchScore(Math.round(matchScore * 10.0) / 10.0)
                .status(Application.ApplicationStatus.PENDING)
                .autoApplied(false)
                .build();
    }

    private double safeCalculateMatchScore(User user, Job job) {
        try {
            return aiService.calculateMatchScore(
                    user.getSkills(), user.getResumeText(),
                    job.getDescription(), job.getRequiredSkills());
        } catch (Exception e) {
            log.warn("AI match scoring failed for user={} job={}: {}", user.getId(), job.getId(), e.getMessage());
            return 0.0;
        }
    }
}
