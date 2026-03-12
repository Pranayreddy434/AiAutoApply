package com.autoapply.service;

import com.autoapply.model.User;
import com.autoapply.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class JobSchedulingService {

    private final AdzunaSearchService adzunaSearchService;
    private final JobService jobService;
    private final UserRepository userRepository;

    /**
     * Fetch jobs from all platforms every 6 hours.
     */
    @Scheduled(fixedRate = 6 * 60 * 60 * 1000, initialDelay = 60000)
    @Transactional
    public void scheduledJobFetching() {
        log.info("Starting scheduled job fetching cycle...");
        List<User> users = userRepository.findAll();
        jobService.deactivateStaleJobs(3);
        
        for (User user : users) {
            if (user.getSkills() != null && !user.getSkills().isBlank()) {
                log.info("Fetching jobs for user: {}", user.getEmail());
                try {
                    int results = adzunaSearchService.searchAndSaveJobs(
                            user.getId(), 
                            user.getSkills(), 
                            user.getLocation(), 
                            user.getJobTitles(), 
                            user.getYearsOfExperience()
                    );
                    log.info("Search results for {}: {}", user.getEmail(), results);
                } catch (Exception e) {
                    log.error("Failed to fetch jobs for user {}: {}", user.getEmail(), e.getMessage());
                }
            }
        }
        log.info("Completed scheduled job fetching cycle.");
    }

    /**
     * Auto-apply to matching jobs every 12 hours.
     * Only applies to jobs with a match score > 75% and fake score < 30.
     */
    @Scheduled(fixedRate = 12 * 60 * 60 * 1000, initialDelay = 300000)
    public void scheduledAutoApply() {
        log.info("Starting scheduled auto-apply cycle...");
        List<User> users = userRepository.findAll();
        
        for (User user : users) {
            // This is a placeholder for a more complex rule-based engine
            log.info("Checking auto-apply eligibility for user: {}", user.getEmail());
            // In a real production system, we would filter matching jobs and call jobService.autoApplyToJob
        }
    }
}
