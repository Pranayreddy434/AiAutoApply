package com.autoapply.service;

import com.autoapply.model.Job;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Slf4j
public class JobFilteringService {

    private static final Set<String> JUNK_KEYWORDS = Set.of(
            "consultancy", "placement", "training", "recruitment", "staffing", 
            "hr solutions", "hr services", "career solutions", "manpower",
            "global solutions", "technologies private limited",
            "staffing solutions", "talent acquisition", "human resource",
            "recruiting solutions", "job consultancy", "consulting services",
            "search group", "partners limited", "manpower services",
            "teamlease", "quess corp", "adecco", "randstad",
            "outsourcing", "it solutions p", "info system"
    );

    private static final Set<String> FAKE_TITLE_KEYWORDS = Set.of(
            "urgent hiring", "immediate joining", "hiring for", "opening for",
            "needed", "wanted", "bulk hiring", "direct joining", "no fees",
            "freshers welcome", "work from home", "immediate start",
            "urgent vacancy", "multiple openings", "apply now"
    );

    private static final Set<String> FAKE_DESCRIPTION_KEYWORDS = Set.of(
            "registration fee", "processing fee", "service charge", "security deposit",
            "laptop security", "consultancy fee", "training fees", "100% job guarantee",
            "pay after job", "telephonic interview only", "chargeable", "refundable",
            "no technical round", "direct selection", "training provided with job",
            "earn money", "daily payment", "no experience required"
    );

    /**
     * Calculates a fake score (0-100) based on heuristics.
     * Higher score means more likely to be fake/junk.
     */
    public int calculateFakeScore(Job job) {
        if (job == null) return 100;

        int score = 0;
        String title = (job.getTitle() != null ? job.getTitle() : "").toLowerCase();
        String company = (job.getCompany() != null ? job.getCompany() : "").toLowerCase();
        String description = (job.getDescription() != null ? job.getDescription() : "").toLowerCase();

        // 1. Company Analysis
        for (String keyword : JUNK_KEYWORDS) {
            if (company.contains(keyword)) {
                score += 30;
                break;
            }
        }
        if (company.equals("hiring for") || company.length() < 2) {
            score += 40;
        }

        // 2. Title Analysis
        int titleFlagCount = 0;
        for (String keyword : FAKE_TITLE_KEYWORDS) {
            if (title.contains(keyword)) {
                titleFlagCount++;
            }
        }
        score += (titleFlagCount * 15);

        // 3. Description Analysis
        for (String keyword : FAKE_DESCRIPTION_KEYWORDS) {
            if (description.contains(keyword)) {
                score += 50; // Major red flag
                break;
            }
        }

        if (description.length() < 200 && description.length() > 0) {
            score += 20; // Very short JDs are suspicious
        }

        // 4. Source checks
        if (job.getSource() == Job.JobSource.LINKEDIN || job.getSource() == Job.JobSource.INDEED) {
            if (description.contains("gmail.com") || description.contains("yahoo.com") || description.contains("outlook.com")) {
                score += 40; // Real companies don't use personal emails on these platforms
            }
        }

        return Math.min(score, 100);
    }

    public boolean isRealJob(Job job) {
        int score = calculateFakeScore(job);
        job.setFakeScore(score);
        
        // If score is 70 or higher, we consider it fake/junk
        return score < 70;
    }

    public List<Job> filterJobs(List<Job> jobs) {
        return jobs.stream()
                .filter(this::isRealJob)
                .collect(Collectors.toList());
    }
}
