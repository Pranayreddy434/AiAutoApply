package com.autoapply.service;

import com.autoapply.automation.JobAutomationProvider;
import com.autoapply.model.Job;
import com.autoapply.model.PlatformAccount;
import com.autoapply.repository.JobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class JobAutomationService {

    private final List<JobAutomationProvider> providers;
    private final JobRepository jobRepository;
    private final NaukriAutoApplyService naukriAutoApplyService;
    private final LinkedInAutoApplyService linkedInAutoApplyService;
    private final IndeedAutoApplyService indeedAutoApplyService;
    private final JobUrlResolver jobUrlResolver;
    private final RealTimeJobSearchService realTimeJobSearchService;

    public void runJobSearch(String userId, String keyword, String location, Integer yearsOfExp) {
        log.info("Running job search for user: {}", userId);
        realTimeJobSearchService.searchAllPlatforms(userId, keyword, location, keyword, yearsOfExp);
    }

    public void runJobSearchForUser(com.autoapply.model.User user) {
        String keyword = user.getJobTitles() != null && !user.getJobTitles().isBlank()
                ? user.getJobTitles().split(",")[0].trim()
                : (user.getSkills() != null && !user.getSkills().isBlank() ? user.getSkills().split(",")[0].trim()
                        : "Software Engineer");

        String location = user.getLocation() != null && !user.getLocation().isBlank() ? user.getLocation() : "India";

        log.info("Triggering automated search for user {} with keyword '{}' and location '{}'", user.getEmail(),
                keyword, location);
        runJobSearch(user.getId(), keyword, location, user.getYearsOfExperience());
    }

    public boolean validateCredentials(PlatformAccount account) {
        log.info("Validating credentials for platform: {}", account.getPlatformName());
        JobAutomationProvider provider = getProvider(account.getPlatformName());
        if (provider != null) {
            return provider.login(account);
        }
        return false;
    }

    public Map<String, Object> apply(String userId, String jobId) {
        return apply(userId, jobId, Map.of());
    }

    public Map<String, Object> apply(String userId, String jobId, Map<String, String> answers) {
        Job job = jobRepository.findById(jobId).orElse(null);
        if (job == null)
            return Map.of("status", "ERROR", "message", "Job not found");
        String resolvedJobUrl = jobUrlResolver.resolve(job);

        log.info("Triggering real-time auto-apply for jobId={}, source={}, user={}", jobId, job.getSource(), userId);

        switch (job.getSource()) {
            case NAUKRI:
                return naukriAutoApplyService.autoApply(userId, job, resolvedJobUrl, answers);
            case LINKEDIN:
                return linkedInAutoApplyService.autoApply(userId, resolvedJobUrl, answers);
            case INDEED:
                return indeedAutoApplyService.autoApply(userId, resolvedJobUrl, answers);
            default:
                return Map.of("status", "ERROR", "message", "Auto-apply not supported for " + job.getSource());
        }
    }

    private JobAutomationProvider getProvider(PlatformAccount.PlatformName platformName) {
        return providers.stream()
                .filter(p -> p.getPlatformName().equals(platformName))
                .findFirst()
                .orElse(null);
    }
}
