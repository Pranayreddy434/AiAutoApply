package com.autoapply.service;

import com.autoapply.model.Job;
import com.autoapply.repository.JobRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class AdzunaSearchService {

    @Value("${adzuna.base-url}")
    private String baseUrl;

    @Value("${adzuna.app-id:}")
    private String appId;

    @Value("${adzuna.app-key:}")
    private String appKey;

    @Value("${adzuna.country:in}")
    private String country;

    private final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build();

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final JobRepository jobRepository;
    private final JobFilteringService jobFilteringService;
    private final DuplicateDetectionService duplicateDetectionService;

    public AdzunaSearchService(JobRepository jobRepository,
                               JobFilteringService jobFilteringService,
                               DuplicateDetectionService duplicateDetectionService) {
        this.jobRepository = jobRepository;
        this.jobFilteringService = jobFilteringService;
        this.duplicateDetectionService = duplicateDetectionService;
    }

    public int searchAndSaveJobs(String userId, String skills, String location, String jobTitles, Integer yearsOfExp) {
        if (appId == null || appId.isBlank() || appKey == null || appKey.isBlank()) {
            log.warn("Skipping Adzuna ingestion because ADZUNA_APP_ID / ADZUNA_APP_KEY are not configured");
            return 0;
        }

        String searchLocation = location == null || location.isBlank() ? "India" : location;
        List<String> queries = buildQueries(skills, jobTitles);
        int saved = 0;

        for (String query : queries) {
            try {
                List<Job> jobs = fetchQuery(query, searchLocation, yearsOfExp);
                List<Job> filtered = duplicateDetectionService.filterDuplicates(jobFilteringService.filterJobs(jobs));
                for (Job job : filtered) {
                    try {
                        jobRepository.save(job);
                        saved++;
                    } catch (Exception e) {
                        log.debug("Skipping duplicate Adzuna job {}: {}", job.getJobUrl(), e.getMessage());
                    }
                }
            } catch (Exception e) {
                log.warn("Adzuna query failed for '{}': {}", query, e.getMessage());
            }
        }

        return saved;
    }

    private List<Job> fetchQuery(String query, String location, Integer yearsOfExp) throws IOException {
        List<Job> jobs = new ArrayList<>();
        for (int page = 1; page <= 2; page++) {
            HttpUrl.Builder urlBuilder = HttpUrl.parse(baseUrl + "/" + country + "/search/" + page).newBuilder()
                    .addQueryParameter("app_id", appId)
                    .addQueryParameter("app_key", appKey)
                    .addQueryParameter("what", query)
                    .addQueryParameter("where", location)
                    .addQueryParameter("results_per_page", "20")
                    .addQueryParameter("sort_by", "date")
                    .addQueryParameter("max_days_old", "7")
                    .addQueryParameter("content-type", "application/json");

            if (yearsOfExp != null) {
                urlBuilder.addQueryParameter("experience", String.valueOf(yearsOfExp));
            }

            Request request = new Request.Builder()
                    .url(urlBuilder.build())
                    .header("Accept", "application/json")
                    .get()
                    .build();

            try (Response response = httpClient.newCall(request).execute()) {
                if (!response.isSuccessful() || response.body() == null) {
                    throw new IOException("Adzuna API error " + response.code());
                }
                JsonNode root = objectMapper.readTree(response.body().string());
                JsonNode results = root.path("results");
                if (!results.isArray() || results.isEmpty()) {
                    continue;
                }
                for (JsonNode item : results) {
                    Job mapped = mapJob(item);
                    if (mapped != null) {
                        jobs.add(mapped);
                    }
                }
            }
        }
        return jobs;
    }

    private Job mapJob(JsonNode item) {
        String title = item.path("title").asText("");
        String company = item.path("company").path("display_name").asText("");
        String location = item.path("location").path("display_name").asText("");
        String url = item.path("redirect_url").asText("");
        String description = item.path("description").asText("");

        if (title.isBlank() || company.isBlank() || url.isBlank()) {
            return null;
        }

        return Job.builder()
                .title(title)
                .company(company)
                .location(location)
                .description(description)
                .jobUrl(url)
                .requiredSkills(extractSkills(description))
                .salaryRange(formatSalary(item))
                .employmentType(item.path("contract_type").asText(""))
                .postedDate(parseDate(item.path("created").asText(null)))
                .companyLogoUrl(null)
                .source(Job.JobSource.ADZUNA)
                .isRemote(isRemote(description, location))
                .isActive(true)
                .build();
    }

    private String formatSalary(JsonNode item) {
        boolean hasMin = item.hasNonNull("salary_min");
        boolean hasMax = item.hasNonNull("salary_max");
        if (!hasMin && !hasMax) {
            return null;
        }
        String min = hasMin ? String.valueOf(Math.round(item.path("salary_min").asDouble())) : "";
        String max = hasMax ? String.valueOf(Math.round(item.path("salary_max").asDouble())) : "";
        return min.isBlank() || max.isBlank() ? (min + max).trim() : min + " - " + max;
    }

    private LocalDateTime parseDate(String created) {
        if (created == null || created.isBlank()) {
            return LocalDateTime.now();
        }
        try {
            return OffsetDateTime.parse(created).toLocalDateTime();
        } catch (Exception e) {
            return LocalDateTime.now();
        }
    }

    private boolean isRemote(String description, String location) {
        String desc = description == null ? "" : description.toLowerCase();
        String loc = location == null ? "" : location.toLowerCase();
        return desc.contains("remote") || desc.contains("work from home") || loc.contains("remote");
    }

    private String extractSkills(String description) {
        if (description == null || description.isBlank()) {
            return "";
        }
        Set<String> matches = new LinkedHashSet<>();
        for (String skill : List.of("java", "spring boot", "angular", "react", "node", "sql", "aws", "docker", "kubernetes", "microservices", "rest api")) {
            if (description.toLowerCase().contains(skill)) {
                matches.add(skill);
            }
        }
        return String.join(", ", matches);
    }

    private List<String> buildQueries(String skills, String jobTitles) {
        LinkedHashSet<String> queries = new LinkedHashSet<>();
        queries.addAll(split(jobTitles, 2));
        queries.addAll(split(skills, 2).stream().map(skill -> skill + " developer").toList());
        if (queries.isEmpty()) {
            queries.add("Software Engineer");
        }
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
