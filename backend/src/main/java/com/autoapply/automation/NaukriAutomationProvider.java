package com.autoapply.automation;

import com.autoapply.automation.naukri.NaukriAutomationService;
import com.autoapply.model.Job;
import com.autoapply.model.PlatformAccount;
import com.autoapply.service.EncryptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class NaukriAutomationProvider implements JobAutomationProvider {

    private final NaukriAutomationService naukriAutomationService;
    private final EncryptionService encryptionService;

    @Override
    public boolean login(PlatformAccount account) {
        log.info("Validating Naukri login with Selenium for {}", account.getUsername());
        return naukriAutomationService.validateCredentials(account);
    }

    @Override
    public List<Job> searchJobs(String keyword, String location, Integer yearsOfExp) {
        log.warn("NaukriAutomationProvider.searchJobs requires a user session. Returning empty set for keyword={}", keyword);
        return List.of();
    }

    public List<Job> searchJobs(PlatformAccount account, String keyword, String location, Integer yearsOfExp) {
        String password = encryptionService.decrypt(account.getEncryptedPassword());
        return naukriAutomationService.searchJobs(
                account.getUserId(),
                account.getUsername(),
                password,
                keyword,
                location,
                yearsOfExp
        );
    }

    @Override
    public Map<String, Object> applyToJob(String jobUrl, String resumePath, String coverLetter) {
        return Map.of(
                "status", "ERROR",
                "message", "Use NaukriAutoApplyService so the Selenium Naukri session can search and click the job from results."
        );
    }

    @Override
    public PlatformAccount.PlatformName getPlatformName() {
        return PlatformAccount.PlatformName.NAUKRI;
    }
}
