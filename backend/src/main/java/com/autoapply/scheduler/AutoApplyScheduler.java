package com.autoapply.scheduler;

import com.autoapply.model.User;
import com.autoapply.repository.UserRepository;
import com.autoapply.service.AutoApplyOrchestratorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class AutoApplyScheduler {

    private final UserRepository userRepository;
    private final AutoApplyOrchestratorService autoApplyOrchestratorService;

    /**
     * Runs every 2 hours to search for new jobs and potentially auto-apply.
     */
    @Scheduled(fixedRate = 2 * 60 * 60 * 1000, initialDelay = 60 * 1000)
    public void runAutoApplyEngine() {
        log.info("Starting scheduled auto-apply engine at {}", LocalDateTime.now());

        // Process users who have auto-apply enabled
        List<User> users = userRepository.findAllAutoApplyEnabledUsers();

        for (User user : users) {
            try {
                autoApplyOrchestratorService.orchestrateSearchAndApply(user.getId());
            } catch (Exception e) {
                log.error("Failed auto-apply cycle for user {}: {}", user.getName(), e.getMessage());
            }
        }
        log.info("Finished scheduled auto-apply engine at {}", LocalDateTime.now());
    }
}
