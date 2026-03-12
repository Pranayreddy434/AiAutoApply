package com.autoapply.service;

import com.autoapply.dto.*;
import com.autoapply.exception.*;
import com.autoapply.model.*;
import com.autoapply.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class JobService {

    private final JobRepository jobRepository;
    private final ApplicationRepository applicationRepository;
    private final UserRepository userRepository;
    private final AiService aiService;
    private final AutoApplyOrchestratorService autoApplyOrchestratorService;
    private final JobUrlResolver jobUrlResolver;
    private final JobFilteringService jobFilteringService;

    public Page<JobDto> getJobs(int page, int size, String keyword, String source, String userId, Integer days) {
        log.debug("Fetching jobs: keyword={}, source={}, userId={}, days={}", keyword, source, userId, days);
        Pageable pageable = PageRequest.of(page, size, Sort.by("postedDate").descending());
        Page<Job> jobs;

        Job.JobSource jobSource = null;
        if (source != null && !source.isBlank() && !source.equalsIgnoreCase("all")
                && !source.equalsIgnoreCase("matching")) {
            try {
                jobSource = Job.JobSource.valueOf(source.toUpperCase());
            } catch (Exception e) {
                log.warn("Invalid job source: {}", source);
            }
        }

        LocalDateTime dateLimit = (days != null && days > 0) ? LocalDateTime.now().minusDays(days) : null;

        try {
            if (keyword != null && !keyword.isBlank()) {
                if (jobSource != null) {
                    if (dateLimit != null) {
                        jobs = jobRepository.searchJobsBySourceAndDate(keyword, jobSource, dateLimit, pageable);
                    } else {
                        jobs = jobRepository.searchJobsBySource(keyword, jobSource, pageable);
                    }
                } else {
                    if (dateLimit != null) {
                        jobs = jobRepository.searchJobsAndDate(keyword, dateLimit, pageable);
                    } else {
                        jobs = jobRepository.searchJobs(keyword, pageable);
                    }
                }
            } else {
                if (jobSource != null) {
                    if (dateLimit != null) {
                        jobs = jobRepository.findByIsActiveTrueAndSourceAndPostedDateAfterOrderByPostedDateDesc(jobSource,
                                dateLimit, pageable);
                    } else {
                        jobs = jobRepository.findByIsActiveTrueAndSourceOrderByPostedDateDesc(jobSource, pageable);
                    }
                } else {
                    if (dateLimit != null) {
                        jobs = jobRepository.findByIsActiveTrueAndPostedDateAfterOrderByPostedDateDesc(dateLimit, pageable);
                    } else {
                        jobs = jobRepository.findByIsActiveTrueOrderByPostedDateDesc(pageable);
                    }
                }
            }
        } catch (Exception e) {
            log.error("Database query failed in getJobs: {}", e.getMessage(), e);
            throw e;
        }

        Set<String> appliedJobIds = getAppliedJobIds(userId);

        return jobs.map(job -> {
            try {
                String resolvedJobUrl = repairJobUrlIfNeeded(job);
                JobDto dto = JobDto.fromJob(job);
                dto.setJobUrl(resolvedJobUrl);
                dto.setIsApplied(appliedJobIds.contains(job.getId()));
                return dto;
            } catch (Exception e) {
                log.error("Error mapping job {} to DTO: {}", job.getId(), e.getMessage());
                // Fallback to basic DTO to avoid crashing the whole page
                return JobDto.builder()
                        .id(job.getId())
                        .title(job.getTitle())
                        .company(job.getCompany())
                        .jobUrl(job.getJobUrl())
                        .build();
            }
        });
    }

    public Page<JobDto> getMatchingJobs(String userId, int page, int size) {
        log.debug("Fetching matching jobs for user: {}", userId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (user.getSkills() == null || user.getSkills().isBlank()) {
            throw new BadRequestException("Please upload your resume first to get job matches");
        }

        // We fetch a larger pool to find matching jobs across the latest postings
        Pageable poolPageable = PageRequest.of(0, 200); 
        List<Job> allJobs = jobRepository.findByIsActiveTrueOrderByPostedDateDesc(poolPageable).getContent();
        Set<String> appliedJobIds = getAppliedJobIds(userId);

        List<JobDto> matchingJobs = allJobs.stream()
                .map(job -> {
                    try {
                        String resolvedJobUrl = repairJobUrlIfNeeded(job);
                        
                        // Calculate Fake Score
                        int fakeScore = jobFilteringService.calculateFakeScore(job);
                        job.setFakeScore(fakeScore);
                        
                        // Calculate Match Score
                        double score = aiService.calculateMatchScore(
                                user.getSkills(), user.getResumeText(),
                                job.getDescription(), job.getRequiredSkills());
                        job.setMatchScore(score);
                        
                        JobDto dto = JobDto.fromJob(job);
                        dto.setJobUrl(resolvedJobUrl);
                        dto.setMatchScore(Math.round(score * 10.0) / 10.0);
                        dto.setFakeScore(fakeScore);
                        dto.setIsApplied(appliedJobIds.contains(job.getId()));
                        return dto;
                    } catch (Exception e) {
                        log.warn("Error processing match for job {}: {}", job.getId(), e.getMessage());
                        return null;
                    }
                })
                .filter(dto -> dto != null && dto.getMatchScore() >= 60.0 && dto.getFakeScore() < 70)
                .sorted(Comparator.comparingDouble(JobDto::getMatchScore).reversed())
                .collect(Collectors.toList());

        int start = Math.min(page * size, matchingJobs.size());
        int end = Math.min(start + size, matchingJobs.size());
        List<JobDto> pageContent = matchingJobs.subList(start, end);

        return new PageImpl<>(pageContent, PageRequest.of(page, size), matchingJobs.size());
    }

    public JobDto getJobById(String jobId, String userId) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found with id: " + jobId));

        String resolvedJobUrl = repairJobUrlIfNeeded(job);
        JobDto dto = JobDto.fromJob(job);
        dto.setJobUrl(resolvedJobUrl);
        if (userId != null) {
            dto.setIsApplied(getAppliedJobIds(userId).contains(jobId));
        }
        return dto;
    }

    public Job saveJob(Job job) {
        if (jobRepository.existsByJobUrl(job.getJobUrl())) {
            return jobRepository.findByJobUrl(job.getJobUrl()).orElse(job);
        }
        return jobRepository.save(job);
    }

    public Job addJobManually(JobDto jobDto) {
        Job job = Job.builder()
                .title(jobDto.getTitle())
                .company(jobDto.getCompany())
                .description(jobDto.getDescription())
                .requiredSkills(jobDto.getRequiredSkills())
                .jobUrl(jobDto.getJobUrl())
                .source(jobDto.getSource() != null ? jobDto.getSource() : Job.JobSource.MANUAL)
                .location(jobDto.getLocation())
                .salaryRange(jobDto.getSalaryRange())
                .experienceRequired(jobDto.getExperienceRequired())
                .employmentType(jobDto.getEmploymentType())
                .isRemote(jobDto.getIsRemote() != null ? jobDto.getIsRemote() : false)
                .postedDate(LocalDateTime.now())
                .isActive(true)
                .build();
        return jobRepository.save(job);
    }

    public Map<String, Object> autoApplyToJob(String userId, String jobId) {
        return autoApplyToJob(userId, jobId, Map.of());
    }

    public Map<String, Object> autoApplyToJob(String userId, String jobId, Map<String, String> answers) {
        return autoApplyOrchestratorService.autoApplyToJob(userId, jobId, answers);
    }

    private Set<String> getAppliedJobIds(String userId) {
        if (userId == null)
            return Set.of();
        return applicationRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .filter(app -> app.getStatus() == Application.ApplicationStatus.APPLIED)
                .map(Application::getJobId)
                .collect(Collectors.toSet());
    }

    public Map<String, Long> getJobStats() {
        Map<String, Long> stats = new HashMap<>();
        List<Object[]> sourceCounts = jobRepository.countJobsBySource();
        long total = 0;
        for (Object[] row : sourceCounts) {
            Job.JobSource source = (Job.JobSource) row[0];
            Long count = (Long) row[1];
            stats.put(source.name(), count);
            total += count;
        }
        stats.put("ALL", total);
        return stats;
    }

    @Transactional
    public int deactivateStaleJobs(int maxAgeDays) {
        if (maxAgeDays <= 0) {
            return 0;
        }
        LocalDateTime cutoff = LocalDateTime.now().minusDays(maxAgeDays);
        int updated = jobRepository.deactivateJobsPostedBefore(cutoff);
        log.info("Marked {} stale jobs inactive using cutoff {}", updated, cutoff);
        return updated;
    }

    private String repairJobUrlIfNeeded(Job job) {
        return jobUrlResolver.resolve(job);
    }
}
