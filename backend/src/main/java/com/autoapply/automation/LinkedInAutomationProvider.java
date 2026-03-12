package com.autoapply.automation;

import com.autoapply.model.Job;
import com.autoapply.model.PlatformAccount;
import com.autoapply.service.EncryptionService;
import com.microsoft.playwright.*;
import com.microsoft.playwright.options.LoadState;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * LinkedInAutomationProvider — handles:
 * 1. Real-time login validation via Playwright (used at Connect Platform time)
 * 2. Job search scraping using current (2024/2025) LinkedIn public job search
 * DOM
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class LinkedInAutomationProvider implements JobAutomationProvider {

    private final PlaywrightBase pwBase;
    private final EncryptionService encryptionService;

    @Override
    public boolean login(PlatformAccount account) {
        String email = account.getUsername();
        String password = encryptionService.decrypt(account.getEncryptedPassword());

        log.info("Validating LinkedIn login for: {}", email);
        try (Playwright playwright = Playwright.create()) {
            Browser browser = playwright.chromium().launch(pwBase.getLaunchOptions());
            BrowserContext context = browser.newContext(pwBase.getContextOptions());
            context.addInitScript("Object.defineProperty(navigator, 'webdriver', {get: () => undefined})");
            Page page = context.newPage();

            page.navigate("https://www.linkedin.com/login");
            page.waitForLoadState(LoadState.NETWORKIDLE);
            pwBase.randomDelay();

            try {
                page.fill("input#username", email);
                Thread.sleep(400);
                page.fill("input#password", password);
                Thread.sleep(300);
                page.click("button[type='submit']");
            } catch (Exception e) {
                // Fallback selectors
                try {
                    page.fill("input[name='session_key']", email);
                    page.fill("input[name='session_password']", password);
                    page.click("button[type='submit']");
                } catch (Exception e2) {
                    log.warn("LinkedIn form selectors changed: {}", e2.getMessage());
                    browser.close();
                    return false;
                }
            }

            page.waitForLoadState(LoadState.NETWORKIDLE);
            pwBase.randomDelay();

            String finalUrl = page.url();
            // Success = not staying on login or checkpoint
            boolean success = !finalUrl.contains("/login") && !finalUrl.contains("checkpoint")
                    && !finalUrl.contains("authwall");

            if (success) {
                log.info("LinkedIn login: Saving session for persistence.");
                context.storageState(new BrowserContext.StorageStateOptions()
                        .setPath(pwBase.getStoragePath(account.getUserId(), "LINKEDIN")));
            }

            browser.close();
            log.info("LinkedIn login validation result: {} (url={})", success, finalUrl);
            return success;

        } catch (Exception e) {
            log.error("LinkedIn login validation error: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public List<Job> searchJobs(String keyword, String location, Integer yearsOfExp) {
        log.info("Searching LinkedIn jobs for: {} in {}", keyword, location);
        List<Job> results = new ArrayList<>();
        try (Playwright playwright = Playwright.create()) {
            Browser browser = playwright.chromium().launch(pwBase.getLaunchOptions());
            BrowserContext context = browser.newContext(pwBase.getContextOptions());
            context.addInitScript("Object.defineProperty(navigator, 'webdriver', {get: () => undefined})");
            Page page = context.newPage();

            // LinkedIn public job search (does not require login for basic listing)
            String encodedKeyword = java.net.URLEncoder.encode(keyword, java.nio.charset.StandardCharsets.UTF_8);
            String encodedLocation = java.net.URLEncoder.encode(location, java.nio.charset.StandardCharsets.UTF_8);
            String searchUrl = String.format(
                    "https://www.linkedin.com/jobs/search/?keywords=%s&location=%s&sortBy=DD",
                    encodedKeyword, encodedLocation);

            page.navigate(searchUrl);
            page.waitForLoadState(LoadState.NETWORKIDLE);
            pwBase.randomDelay();

            // Scroll to load more jobs
            page.evaluate("window.scrollTo(0, document.body.scrollHeight)");
            pwBase.randomDelay();

            // LinkedIn 2024 job card selectors
            String[] cardSelectors = {
                    ".jobs-search__results-list li",
                    ".base-card",
                    "[data-entity-urn]"
            };

            Locator jobCards = null;
            for (String sel : cardSelectors) {
                Locator candidate = page.locator(sel);
                if (candidate.count() > 0) {
                    jobCards = candidate;
                    break;
                }
            }
            if (jobCards == null) {
                browser.close();
                return results;
            }

            int count = Math.min(jobCards.count(), 15);
            for (int i = 0; i < count; i++) {
                try {
                    Locator card = jobCards.nth(i);
                    String title = card.locator(".base-search-card__title, h3.base-search-card__title").first()
                            .innerText().trim();
                    String company = card.locator(".base-search-card__subtitle, h4.base-search-card__subtitle").first()
                            .innerText().trim();
                    String loc = card.locator(".job-search-card__location, .base-search-card__metadata").first()
                            .innerText().trim();
                    String url = card.locator("a.base-card__full-link, a[href*='/jobs/']").first().getAttribute("href");
                    if (url != null && url.startsWith("/")) {
                        url = "https://www.linkedin.com" + url;
                    }

                    if (title.isEmpty() || url == null)
                        continue;

                    results.add(Job.builder()
                            .title(title)
                            .company(company)
                            .location(loc)
                            .jobUrl(url)
                            .source(Job.JobSource.LINKEDIN)
                            .postedDate(LocalDateTime.now())
                            .isActive(true)
                            .build());
                } catch (Exception ignored) {
                }
            }
            browser.close();
            log.info("Found {} LinkedIn jobs for keyword={}", results.size(), keyword);
        } catch (Exception e) {
            log.error("LinkedIn job search failed: {}", e.getMessage());
        }
        return results;
    }

    @Override
    public Map<String, Object> applyToJob(String jobUrl, String resumePath, String coverLetter) {
        // Full apply logic is in LinkedInAutoApplyService
        log.info("LinkedInAutomationProvider.applyToJob called for: {}", jobUrl);
        return Map.of("status", "REDIRECT", "message", "Use LinkedInAutoApplyService for full apply automation.");
    }

    @Override
    public PlatformAccount.PlatformName getPlatformName() {
        return PlatformAccount.PlatformName.LINKEDIN;
    }
}
