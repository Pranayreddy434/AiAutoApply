package com.autoapply.controller;

import com.autoapply.dto.JobDto;
import com.autoapply.model.Job;
import com.autoapply.model.User;
import com.autoapply.repository.UserRepository;
import com.autoapply.service.JobService;
import com.autoapply.service.NaukriAutoApplyService;
import com.autoapply.service.NaukriSearchService;
import com.autoapply.service.LinkedInAutoApplyService;
import com.autoapply.service.LinkedInSearchService;
import com.autoapply.service.IndeedAutoApplyService;
import com.autoapply.service.IndeedSearchService;
import com.autoapply.service.AutoApplyOrchestratorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/jobs")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Jobs", description = "Job listing and matching APIs")
@SecurityRequirement(name = "Bearer Authentication")
public class JobController {

    private final JobService jobService;
    private final NaukriSearchService naukriSearchService;
    private final NaukriAutoApplyService naukriAutoApplyService;
    private final LinkedInSearchService linkedinSearchService;
    private final LinkedInAutoApplyService linkedinAutoApplyService;
    private final IndeedSearchService indeedSearchService;
    private final IndeedAutoApplyService indeedAutoApplyService;
    private final AutoApplyOrchestratorService autoApplyOrchestratorService;
    private final UserRepository userRepository;

    @GetMapping
    @Operation(summary = "Get all active jobs with pagination")
    public ResponseEntity<Page<JobDto>> getJobs(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String source,
            @RequestParam(required = false) Integer days) {
        String userId = getUserId(userDetails);
        return ResponseEntity.ok(jobService.getJobs(page, size, keyword, source, userId, days));
    }

    @GetMapping("/stats")
    @Operation(summary = "Get counts of active jobs by source")
    public ResponseEntity<Map<String, Long>> getJobStats() {
        return ResponseEntity.ok(jobService.getJobStats());
    }

    @GetMapping("/matching")
    @Operation(summary = "Get AI-matched jobs for current user (>60% match)")
    public ResponseEntity<Page<JobDto>> getMatchingJobs(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        String userId = getUserId(userDetails);
        return ResponseEntity.ok(jobService.getMatchingJobs(userId, page, size));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get job details by ID")
    public ResponseEntity<JobDto> getJobById(
            @PathVariable String id,
            @AuthenticationPrincipal UserDetails userDetails) {
        String userId = getUserId(userDetails);
        return ResponseEntity.ok(jobService.getJobById(id, userId));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Add a job manually (Admin only)")
    public ResponseEntity<Job> addJob(@RequestBody JobDto jobDto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(jobService.addJobManually(jobDto));
    }

    @PostMapping("/{id}/auto-apply")
    @Operation(summary = "Auto-apply to a job using the correct connected platform account")
    public ResponseEntity<Map<String, Object>> autoApplyToJob(
            @PathVariable String id,
            @RequestBody(required = false) Map<String, Object> body,
            @AuthenticationPrincipal UserDetails userDetails) {
        String userId = getUserId(userDetails);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(jobService.autoApplyToJob(userId, id, extractAnswers(body)));
    }

    /**
     * Trigger a Naukri job search based on the current user's resume skills.
     */
    @PostMapping("/naukri/search")
    @Operation(summary = "Search Naukri jobs based on user resume skills")
    public ResponseEntity<Map<String, Object>> searchNaukriJobs(
            @AuthenticationPrincipal UserDetails userDetails) {
        String userId = getUserId(userDetails);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return ResponseEntity.notFound().build();
        }

        if (user.getSkills() == null || user.getSkills().isBlank()) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", "Please upload your resume first before searching Naukri jobs.",
                            "jobsFound", 0));
        }

        try {
            int jobsFound = naukriSearchService.searchAndSaveNaukriJobs(
                    userId,
                    user.getSkills(),
                    user.getLocation(),
                    user.getJobTitles(),
                    user.getYearsOfExperience());

            return ResponseEntity.ok(Map.of(
                    "message",
                    jobsFound > 0 ? jobsFound + " Adzuna jobs found and added to your job board!"
                            : "No new Adzuna jobs found. Try again later.",
                    "jobsFound", jobsFound));
        } catch (Exception e) {
            log.warn("Adzuna-backed search encountered an error: {}", e.getMessage());
            return ResponseEntity.ok(Map.of(
                    "message", "Job search completed. Check your job board.",
                    "jobsFound", 0));
        }
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh jobs across Naukri, LinkedIn, and Indeed for the current user")
    public ResponseEntity<Map<String, Object>> refreshJobs(
            @AuthenticationPrincipal UserDetails userDetails) {
        String userId = getUserId(userDetails);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return ResponseEntity.notFound().build();
        }
        if (user.getSkills() == null || user.getSkills().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "message", "Please upload your resume first before refreshing jobs.",
                    "jobsFound", 0));
        }

        // Use orchestrator for background task
        autoApplyOrchestratorService.orchestrateSearchAndApply(userId);

        return ResponseEntity.ok(Map.of(
                "message", "Job search and auto-apply orchestration started in the background. Check your dashboard in a few minutes.",
                "status", "STARTED"));
    }

    @PostMapping("/orchestrate")
    @Operation(summary = "Start full search-apply orchestration loop")
    public ResponseEntity<Map<String, String>> orchestrate(@AuthenticationPrincipal UserDetails userDetails) {
        String userId = getUserId(userDetails);
        autoApplyOrchestratorService.orchestrateSearchAndApply(userId);
        return ResponseEntity.accepted().body(Map.of("message", "Orchestration loop started."));
    }

    /**
     * AUTO-APPLY: Uses Playwright headless browser to log into Naukri
     * with the user's saved credentials and click Apply on the given job URL.
     * No manual login required!
     */
    @PostMapping("/naukri/auto-apply")
    @Operation(summary = "Auto-apply to a Naukri job using saved credentials (no manual login)")
    public ResponseEntity<Map<String, Object>> autoApplyNaukri(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody Map<String, Object> body) {
        String userId = getUserId(userDetails);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        String jobUrl = body.get("jobUrl") == null ? null : String.valueOf(body.get("jobUrl"));
        if (jobUrl == null || jobUrl.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "status", "ERROR",
                    "message", "jobUrl is required"));
        }

        log.info("Auto-apply request from user={} for jobUrl={}", userId, jobUrl);
        Map<String, Object> result = naukriAutoApplyService.autoApply(userId, null, jobUrl, extractAnswers(body));
        return ResponseEntity.ok(result);
    }

    // ── LinkedIn ─────────────────────────────────────────────────────────────

    @PostMapping("/linkedin/search")
    public ResponseEntity<Map<String, Object>> searchLinkedInJobs(@AuthenticationPrincipal UserDetails userDetails) {
        String userId = getUserId(userDetails);
        if (userId == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        User user = userRepository.findById(userId).orElse(null);
        if (user == null)
            return ResponseEntity.notFound().build();
        if (user.getSkills() == null || user.getSkills().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Upload your resume first.", "jobsFound", 0));
        }
        try {
            int jobsFound = linkedinSearchService.searchAndSaveLinkedInJobs(userId,
                    user.getSkills(), user.getLocation(),
                    user.getJobTitles(), user.getYearsOfExperience());
            return ResponseEntity.ok(Map.of("message",
                    jobsFound > 0 ? jobsFound + " Adzuna jobs found!" : "No new Adzuna jobs found.", "jobsFound",
                    jobsFound));
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("message", "Adzuna search completed.", "jobsFound", 0));
        }
    }

    @PostMapping("/linkedin/auto-apply")
    public ResponseEntity<Map<String, Object>> autoApplyLinkedIn(@AuthenticationPrincipal UserDetails userDetails,
            @RequestBody Map<String, Object> body) {
        String userId = getUserId(userDetails);
        if (userId == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        String jobUrl = body.get("jobUrl") == null ? null : String.valueOf(body.get("jobUrl"));
        if (jobUrl == null || jobUrl.isBlank())
            return ResponseEntity.badRequest().body(Map.of("status", "ERROR", "message", "jobUrl is required"));
        Map<String, Object> result = linkedinAutoApplyService.autoApply(userId, jobUrl, extractAnswers(body));
        return ResponseEntity.ok(result);
    }

    // ── Indeed ─────────────────────────────────────────────────────────────

    @PostMapping("/indeed/search")
    public ResponseEntity<Map<String, Object>> searchIndeedJobs(@AuthenticationPrincipal UserDetails userDetails) {
        String userId = getUserId(userDetails);
        if (userId == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        User user = userRepository.findById(userId).orElse(null);
        if (user == null)
            return ResponseEntity.notFound().build();
        if (user.getSkills() == null || user.getSkills().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Upload your resume first.", "jobsFound", 0));
        }
        try {
            int jobsFound = indeedSearchService.searchAndSaveIndeedJobs(userId,
                    user.getSkills(), user.getLocation(),
                    user.getJobTitles(), user.getYearsOfExperience());
            return ResponseEntity.ok(
                    Map.of("message", jobsFound > 0 ? jobsFound + " Adzuna jobs found!" : "No new Adzuna jobs found.",
                            "jobsFound", jobsFound));
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("message", "Adzuna search completed.", "jobsFound", 0));
        }
    }

    @PostMapping("/indeed/auto-apply")
    public ResponseEntity<Map<String, Object>> autoApplyIndeed(@AuthenticationPrincipal UserDetails userDetails,
            @RequestBody Map<String, Object> body) {
        String userId = getUserId(userDetails);
        if (userId == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        String jobUrl = body.get("jobUrl") == null ? null : String.valueOf(body.get("jobUrl"));
        if (jobUrl == null || jobUrl.isBlank())
            return ResponseEntity.badRequest().body(Map.of("status", "ERROR", "message", "jobUrl is required"));
        Map<String, Object> result = indeedAutoApplyService.autoApply(userId, jobUrl, extractAnswers(body));
        return ResponseEntity.ok(result);
    }

    // ─────────────────────────────────────────────────────────────────────────

    private String getUserId(UserDetails userDetails) {
        if (userDetails == null)
            return null;
        return userRepository.findByEmail(userDetails.getUsername())
                .map(u -> u.getId()).orElse(null);
    }

    @SuppressWarnings("unchecked")
    private Map<String, String> extractAnswers(Map<String, Object> body) {
        if (body == null || !(body.get("answers") instanceof Map<?, ?> rawAnswers)) {
            return Map.of();
        }

        Map<String, String> answers = new java.util.HashMap<>();
        rawAnswers.forEach((key, value) -> {
            if (key != null && value != null) {
                answers.put(String.valueOf(key), String.valueOf(value));
            }
        });
        return answers;
    }
}
