package com.autoapply.automation.naukri;

import com.autoapply.model.Job;
import com.autoapply.model.PlatformAccount;
import com.autoapply.service.EncryptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.WebDriver;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class NaukriAutomationService {

    private final SeleniumDriverFactory driverFactory;
    private final LoginManager loginManager;
    private final JobSearchNavigator jobSearchNavigator;
    private final JobApplyExecutor jobApplyExecutor;
    private final CookieStoreManager cookieStoreManager;
    private final EncryptionService encryptionService;

    public boolean validateCredentials(PlatformAccount account) {
        WebDriver driver = driverFactory.createDriver();
        try {
            String password = encryptionService.decrypt(account.getEncryptedPassword());
            return loginManager.performLogin(driver, account.getUserId(), account.getUsername(), password);
        } catch (Exception e) {
            log.warn("Naukri Selenium login validation failed: {}", e.getMessage());
            return false;
        } finally {
            driver.quit();
        }
    }

    public List<Job> searchJobs(String userId, String email, String password, String keyword, String location, Integer yearsOfExp) {
        return withRetry("searchJobs", () -> {
            WebDriver driver = driverFactory.createDriver();
            try {
                ensureAuthenticated(driver, userId, email, password);
                List<Job> jobs = jobSearchNavigator.searchJobs(driver, keyword, location, yearsOfExp);
                cookieStoreManager.saveCookies(userId, driver.manage().getCookies().stream().toList());
                return jobs;
            } finally {
                driver.quit();
            }
        }, List.of());
    }

    public Map<String, Object> applyToJob(String userId, String email, String password, Job job, String keyword, String location, Integer yearsOfExp) {
        return withRetry("applyToJob", () -> {
            WebDriver driver = driverFactory.createDriver();
            try {
                ensureAuthenticated(driver, userId, email, password);

                JobSearchNavigator.JobDetailsResult details = jobSearchNavigator.openJobFromSearch(
                        driver, keyword, location, yearsOfExp,
                        job != null ? job.getTitle() : "",
                        job != null ? job.getCompany() : "");

                if (!details.opened() && jobSearchNavigator.isRedirectedToHomepage(driver)) {
                    cookieStoreManager.clearCookies(userId);
                    if (!loginManager.performLogin(driver, userId, email, password)) {
                        return Map.of("status", "LOGIN_FAILED", "message", "Naukri session expired and re-login failed.");
                    }
                    details = jobSearchNavigator.openJobFromSearch(
                            driver, keyword, location, yearsOfExp,
                            job != null ? job.getTitle() : "",
                            job != null ? job.getCompany() : "");
                }

                if (!details.opened()) {
                    return Map.of(
                            "status", "MANUAL_APPLY_REQUIRED",
                            "url", details.url() != null ? details.url() : buildFallbackSearchUrl(keyword, location),
                            "platform", "NAUKRI",
                            "message", "Could not open the Naukri job details via direct URL. Use the search-result flow manually once.");
                }

                Map<String, Object> result = new HashMap<>(jobApplyExecutor.apply(driver));
                result.putIfAbsent("url", details.url());
                result.putIfAbsent("jobId", details.jobId());
                result.putIfAbsent("jobDescription", details.description());
                cookieStoreManager.saveCookies(userId, driver.manage().getCookies().stream().toList());
                return result;
            } finally {
                driver.quit();
            }
        }, Map.of("status", "ERROR", "message", "Naukri apply failed after retries."));
    }

    private void ensureAuthenticated(WebDriver driver, String userId, String email, String password) {
        if (!loginManager.ensureLoggedIn(driver, userId, email, password)) {
            throw new IllegalStateException("Naukri login failed");
        }
    }

    private String buildFallbackSearchUrl(String keyword, String location) {
        return "https://www.naukri.com/jobs-in-india?k=" + URLEncoder.encode(keyword == null ? "" : keyword, StandardCharsets.UTF_8)
                + "&l=" + URLEncoder.encode(location == null ? "India" : location, StandardCharsets.UTF_8);
    }

    private <T> T withRetry(String action, RetrySupplier<T> supplier, T fallback) {
        for (int attempt = 1; attempt <= 2; attempt++) {
            try {
                log.info("Naukri {} attempt {}", action, attempt);
                return supplier.get();
            } catch (Exception e) {
                log.warn("Naukri {} attempt {} failed: {}", action, attempt, e.getMessage());
            }
        }
        return fallback;
    }

    @FunctionalInterface
    private interface RetrySupplier<T> {
        T get() throws Exception;
    }
}
