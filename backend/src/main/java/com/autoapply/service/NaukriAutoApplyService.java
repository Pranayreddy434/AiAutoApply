package com.autoapply.service;

import com.autoapply.automation.naukri.NaukriAutomationService;
import com.autoapply.model.Job;
import com.autoapply.model.PlatformAccount;
import com.autoapply.repository.PlatformAccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class NaukriAutoApplyService {

    private final PlatformAccountRepository platformAccountRepository;
    private final EncryptionService encryptionService;
    private final AutoApplyQuestionService autoApplyQuestionService;
    private final NaukriAutomationService naukriAutomationService;

    public Map<String, Object> autoApply(String userId, Job job, String jobUrl) {
        return autoApply(userId, job, jobUrl, Map.of());
    }

    public Map<String, Object> autoApply(String userId, Job job, String jobUrl, Map<String, String> answers) {
        PlatformAccount account = platformAccountRepository
                .findByUserIdAndPlatformName(userId, PlatformAccount.PlatformName.NAUKRI)
                .orElse(null);

        if (account == null) {
            return Map.of("status", "ERROR", "message", "Naukri account not connected.");
        }

        autoApplyQuestionService.saveAnswers(userId, PlatformAccount.PlatformName.NAUKRI, answers);

        String password = encryptionService.decrypt(account.getEncryptedPassword());
        String keyword = job != null && job.getTitle() != null && !job.getTitle().isBlank()
                ? job.getTitle()
                : inferKeywordFromJobUrl(jobUrl);
        String location = job != null && job.getLocation() != null && !job.getLocation().isBlank()
                ? job.getLocation()
                : "India";
        Integer yearsOfExp = extractYears(job);

        Map<String, Object> result = naukriAutomationService.applyToJob(
                userId,
                account.getUsername(),
                password,
                job,
                keyword,
                location,
                yearsOfExp
        );

        if (!result.containsKey("url") && jobUrl != null && !jobUrl.isBlank()) {
            result = new java.util.HashMap<>(result);
            result.put("url", jobUrl);
        }
        return result;
    }

    private String inferKeywordFromJobUrl(String jobUrl) {
        if (jobUrl == null || jobUrl.isBlank()) {
            return "Software Engineer";
        }
        try {
            String path = java.net.URI.create(jobUrl).getPath();
            String slug = path == null ? jobUrl : path.substring(path.lastIndexOf('/') + 1);
            slug = slug.replace("job-listings-", "")
                    .replaceAll("-\\d{2,}.*$", "")
                    .replace('-', ' ')
                    .trim();
            return slug.isBlank() ? "Software Engineer" : slug;
        } catch (Exception e) {
            return "Software Engineer";
        }
    }

    private Integer extractYears(Job job) {
        if (job == null || job.getExperienceRequired() == null) {
            return null;
        }
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("(\\d+)").matcher(job.getExperienceRequired());
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : null;
    }
}
