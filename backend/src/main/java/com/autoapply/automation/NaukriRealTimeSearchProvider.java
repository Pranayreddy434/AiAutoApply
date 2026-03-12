package com.autoapply.automation;

import com.autoapply.automation.naukri.NaukriAutomationService;
import com.autoapply.model.Job;
import com.autoapply.model.PlatformAccount;
import com.autoapply.repository.PlatformAccountRepository;
import com.autoapply.service.EncryptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class NaukriRealTimeSearchProvider implements RealTimeJobSearchProvider {

    private final PlatformAccountRepository platformAccountRepository;
    private final EncryptionService encryptionService;
    private final NaukriAutomationService naukriAutomationService;

    @Override
    public PlatformAccount.PlatformName getPlatformName() {
        return PlatformAccount.PlatformName.NAUKRI;
    }

    @Override
    public List<Job> searchJobs(String userId, String keyword, String location, Integer yearsOfExp) {
        PlatformAccount account = platformAccountRepository
                .findByUserIdAndPlatformName(userId, PlatformAccount.PlatformName.NAUKRI)
                .orElse(null);

        if (account == null) {
            log.warn("Skipping Naukri real-time Selenium search because account is not connected for user {}", userId);
            return List.of();
        }

        return naukriAutomationService.searchJobs(
                userId,
                account.getUsername(),
                encryptionService.decrypt(account.getEncryptedPassword()),
                keyword,
                location,
                yearsOfExp
        );
    }
}
