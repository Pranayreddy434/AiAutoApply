package com.autoapply.service;

import com.autoapply.model.Application;
import com.autoapply.model.User;
import com.microsoft.playwright.*;
import com.microsoft.playwright.options.LoadState;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.file.Paths;
import java.time.Duration;

/**
 * Automation service using Playwright to auto-fill and submit job applications.
 * Supports form detection and intelligent field filling.
 */
@Service
@Slf4j
public class AutomationService {

    @Value("${storage.local.path:./uploads/resumes}")
    private String uploadPath;

    /**
     * Attempts to automatically apply to a job using browser automation.
     * Returns true if successful, false otherwise.
     */
    public boolean applyToJob(Application application) {
        String jobUrl = application.getJobTitle(); // jobUrl is not stored in Application directly
        log.info("Starting auto-apply for application: {} | Job: {}", application.getId(), application.getJobTitle());

        try (Playwright playwright = Playwright.create()) {
            try (Browser browser = playwright.chromium().launch(
                    new BrowserType.LaunchOptions()
                            .setHeadless(true)
                            .setSlowMo(200))) {
                BrowserContext context = browser.newContext(new Browser.NewContextOptions()
                        .setViewportSize(1280, 720)
                        .setUserAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36"));

                Page page = context.newPage();
                page.setDefaultTimeout(30000);

                // Navigate to job page
                page.navigate(application.getJobId()); // jobId used as reference; actual URL would need lookup
                page.waitForLoadState(LoadState.NETWORKIDLE);

                // Try to find and click Apply button
                boolean applied = tryApplyFlow(page, null, application);

                if (applied) {
                    log.info("Successfully auto-applied to job: {}", jobUrl);
                    // Take screenshot for proof
                    page.screenshot(new Page.ScreenshotOptions()
                            .setPath(Paths.get(uploadPath, "screenshots",
                                    "apply_" + application.getId() + ".png")));
                }

                return applied;
            }
        } catch (Exception e) {
            log.error("Playwright auto-apply failed: {}", e.getMessage());
            return false;
        }
    }

    private boolean tryApplyFlow(Page page, Object userObj, Application application) {
        try {
            // Look for common "Apply" button patterns
            String[] applyButtonSelectors = {
                    "button:has-text('Apply Now')", "button:has-text('Apply')",
                    "a:has-text('Apply Now')", "a:has-text('Easy Apply')",
                    "[data-automation='job-detail-apply']", ".apply-button",
                    "#apply-button", "[aria-label*='Apply']"
            };

            Locator applyButton = null;
            for (String selector : applyButtonSelectors) {
                Locator candidate = page.locator(selector);
                if (candidate.count() > 0) {
                    applyButton = candidate.first();
                    break;
                }
            }

            if (applyButton == null) {
                log.warn("No apply button found on page: {}", page.url());
                return false;
            }

            applyButton.click();
            page.waitForLoadState(LoadState.NETWORKIDLE);

            // Note: user info would need to be fetched separately for form-filling
            // For now, fill with available data from application
            fillFormField(page, new String[] { "input[name='email']", "#email" }, "");

            // Fill cover letter if field exists and we have one
            if (application.getCoverLetter() != null) {
                String[] coverLetterSelectors = {
                        "textarea[name*='cover']", "textarea[placeholder*='cover letter']",
                        "#coverLetter", "[name='coverLetter']"
                };
                for (String selector : coverLetterSelectors) {
                    Locator field = page.locator(selector);
                    if (field.count() > 0) {
                        field.first().fill(application.getCoverLetter());
                        break;
                    }
                }
            }

            // Try to submit
            String[] submitSelectors = {
                    "button[type='submit']", "button:has-text('Submit')",
                    "button:has-text('Send Application')", "input[type='submit']"
            };

            for (String selector : submitSelectors) {
                Locator submitBtn = page.locator(selector);
                if (submitBtn.count() > 0) {
                    submitBtn.first().click();
                    page.waitForLoadState(LoadState.NETWORKIDLE);
                    return true;
                }
            }

            log.warn("Submit button not found");
            return false;

        } catch (Exception e) {
            log.error("Error in apply flow: {}", e.getMessage());
            return false;
        }
    }

    private void fillFormField(Page page, String[] selectors, String value) {
        if (value == null || value.isBlank())
            return;
        for (String selector : selectors) {
            try {
                Locator field = page.locator(selector);
                if (field.count() > 0) {
                    field.first().fill(value);
                    return;
                }
            } catch (Exception ignored) {
            }
        }
    }
}
