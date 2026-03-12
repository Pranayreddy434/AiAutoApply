package com.autoapply.service;

import com.autoapply.model.Job;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Slf4j
public class DuplicateDetectionService {

    /**
     * Highly simplified duplicate detection based on title and company normalized strings.
     * In a full production system, this would use description cosine similarity.
     */
    public List<Job> filterDuplicates(List<Job> jobs) {
        Set<String> seen = new HashSet<>();
        return jobs.stream()
                .filter(job -> {
                    String identifier = normalize(job.getTitle() + "|" + job.getCompany());
                    return seen.add(identifier);
                })
                .collect(Collectors.toList());
    }

    private String normalize(String text) {
        if (text == null) return "";
        return text.toLowerCase().replaceAll("[^a-z0-9]", "");
    }
}
