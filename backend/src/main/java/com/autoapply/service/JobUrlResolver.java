package com.autoapply.service;

import com.autoapply.model.Job;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class JobUrlResolver {

    public String resolve(Job job) {
        if (job == null) {
            return "";
        }

        String rawUrl = normalize(job.getJobUrl());
        if (job.getSource() == Job.JobSource.NAUKRI) {
            return resolveNaukriUrl(job);
        }
        return rawUrl;
    }

    private String resolveNaukriUrl(Job job) {
        String rawUrl = normalize(job.getJobUrl());

        if (isValidNaukriJobUrl(rawUrl)) {
            return rawUrl;
        }

        // Fall back to direct JD format only when the stored URL is unusable.
        String jobId = extractNaukriJobId(rawUrl);
        if (jobId != null) {
            return "https://www.naukri.com/job-listings-" + jobId;
        }

        String titleSlug = slugify(job.getTitle());
        String locationSlug = slugify(job.getLocation());
        String company = normalize(job.getCompany());

        String query = URLEncoder.encode(
                (normalize(job.getTitle()) + " " + company).trim(),
                StandardCharsets.UTF_8);

        if (!titleSlug.isBlank() && !locationSlug.isBlank()) {
            return "https://www.naukri.com/" + titleSlug + "-jobs-in-" + locationSlug + "?k=" + query;
        }

        if (!titleSlug.isBlank()) {
            return "https://www.naukri.com/" + titleSlug + "-jobs?k=" + query;
        }

        return "https://www.naukri.com/jobs-in-india?k=" + query;
    }

    private String extractNaukriJobId(String url) {
        if (url == null || url.isBlank()) return null;
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("(\\d{8,})").matcher(url);
        return matcher.find() ? matcher.group(1) : null;
    }

    private boolean isValidNaukriJobUrl(String url) {
        if (url.isBlank()) {
            return false;
        }

        String normalized = url.toLowerCase(Locale.ROOT);
        if (!normalized.startsWith("http") || !normalized.contains("naukri.com")) {
            return false;
        }

        // jd or job-listings are valid
        return (normalized.contains("job-listings") || normalized.contains("/jd/"))
                && !normalized.contains("/mnjuser/")
                && !normalized.contains("/nlogin/")
                && !normalized.contains("/profile")
                && !normalized.contains("/dashboard")
                && !normalized.contains("/homepage");
    }

    private String slugify(String value) {
        return normalize(value)
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }
}
