package com.autoapply.service;

import com.autoapply.automation.RealTimeJobSearchProvider;
import com.autoapply.model.Job;
import com.autoapply.model.PlatformAccount;
import com.autoapply.repository.JobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class RealTimeJobSearchService {

    private final List<RealTimeJobSearchProvider> providers;
    private final JobRepository jobRepository;
    private final JobFilteringService jobFilteringService;
    private final DuplicateDetectionService duplicateDetectionService;

    public int searchAndSave(String userId, PlatformAccount.PlatformName platform, String skills, String location,
            String jobTitles, Integer yearsOfExp) {
        RealTimeJobSearchProvider provider = providers.stream()
                .filter(candidate -> candidate.getPlatformName() == platform)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No real-time search provider for " + platform));

        String searchLocation = location == null || location.isBlank() ? "India" : location;
        List<String> queries = buildQueries(skills, jobTitles);
        int saved = 0;

        for (String query : queries) {
            try {
                // Add a small delay between each platform query to prevent bot detection
                Thread.sleep(2000 + (long)(Math.random() * 3000));
                
                List<Job> jobs = provider.searchJobs(userId, query, searchLocation, yearsOfExp);
                List<Job> filteredJobs = jobFilteringService.filterJobs(jobs);
                List<Job> uniqueJobs = duplicateDetectionService.filterDuplicates(filteredJobs);
                
                for (Job job : uniqueJobs) {
                    try {
                        jobRepository.save(job);
                        saved++;
                    } catch (Exception e) {
                        log.debug("Skipping duplicate {} job {}: {}", platform, job.getJobUrl(), e.getMessage());
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                log.error("Error in real-time search loop for query {}: {}", query, e.getMessage());
            }
        }

        return saved;
    }

    public Map<PlatformAccount.PlatformName, Integer> searchAllPlatforms(
            String userId, String skills, String location, String jobTitles, Integer yearsOfExp) {
        return providers.stream().collect(Collectors.toMap(
                RealTimeJobSearchProvider::getPlatformName,
                provider -> searchAndSave(userId, provider.getPlatformName(), skills, location, jobTitles, yearsOfExp)));
    }

    private List<String> buildQueries(String skills, String jobTitles) {
        LinkedHashSet<String> queries = new LinkedHashSet<>();
        // Prioritize specific job titles
        queries.addAll(split(jobTitles, 2));
        // Fallback to primary skills
        queries.addAll(split(skills, 2).stream().map(skill -> skill + " developer").toList());
        
        if (queries.isEmpty()) {
            queries.add("Software Engineer");
        }
        
        // Return only the top 3 most relevant queries to prevent excessive browser sessions
        return new ArrayList<>(queries).subList(0, Math.min(queries.size(), 3));
    }

    private List<String> split(String value, int limit) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return java.util.Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(part -> !part.isBlank() && part.length() > 2)
                .distinct()
                .limit(limit)
                .toList();
    }
}
