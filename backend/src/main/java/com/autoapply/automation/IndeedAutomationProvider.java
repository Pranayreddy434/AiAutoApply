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
 * IndeedAutomationProvider — handles:
 * 1. Real-time login validation via Playwright (used at Connect Platform time)
 * 2. Job search scraping using current (2024/2025) Indeed DOM selectors
 * Indeed uses Google one-tap or email-based two-step login.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class IndeedAutomationProvider implements JobAutomationProvider {

    private final PlaywrightBase pwBase;
    private final EncryptionService encryptionService;

    @Override
    public boolean login(PlatformAccount account) {
        String email = account.getUsername();
        String password = encryptionService.decrypt(account.getEncryptedPassword());

        log.info("Validating Indeed login for: {}", email);
        try (Playwright playwright = Playwright.create()) {
            Browser browser = playwright.chromium().launch(pwBase.getLaunchOptions());
            BrowserContext context = browser.newContext(pwBase.getContextOptions());
            context.addInitScript("Object.defineProperty(navigator, 'webdriver', {get: () => undefined})");
            Page page = context.newPage();

            page.navigate("https://secure.indeed.com/account/login");
            page.waitForLoadState(LoadState.NETWORKIDLE);
            pwBase.randomDelay();

            // Step 1: Enter email
            String[] emailSelectors = {
                    "input[type='email']",
                    "input[name='__email']",
                    "input[id*='email']",
                    "input[placeholder*='Email']"
            };
            boolean emailFilled = false;
            for (String sel : emailSelectors) {
                try {
                    Locator el = page.locator(sel).first();
                    if (el.isVisible(new Locator.IsVisibleOptions().setTimeout(3000))) {
                        el.fill(email);
                        emailFilled = true;
                        break;
                    }
                } catch (Exception ignored) {
                }
            }
            if (!emailFilled) {
                browser.close();
                return false;
            }

            try {
                page.click("button[type='submit']");
            } catch (Exception e) {
                page.keyboard().press("Enter");
            }
            page.waitForLoadState(LoadState.NETWORKIDLE);
            pwBase.randomDelay();

            // Step 2: Enter password
            String[] pwdSelectors = {
                    "input[type='password']",
                    "input[name='__password']",
                    "input[id*='password']"
            };
            boolean pwdFilled = false;
            for (String sel : pwdSelectors) {
                try {
                    Locator el = page.locator(sel).first();
                    if (el.isVisible(new Locator.IsVisibleOptions().setTimeout(4000))) {
                        el.fill(password);
                        pwdFilled = true;
                        break;
                    }
                } catch (Exception ignored) {
                }
            }
            if (!pwdFilled) {
                browser.close();
                return false;
            }

            try {
                page.click("button[type='submit']");
            } catch (Exception e) {
                page.keyboard().press("Enter");
            }
            page.waitForLoadState(LoadState.NETWORKIDLE);
            pwBase.randomDelay();

            String finalUrl = page.url();
            boolean success = !finalUrl.contains("login") && !finalUrl.contains("captcha")
                    && !finalUrl.contains("challenge");

            if (success) {
                log.info("Indeed login: Saving session for persistence.");
                context.storageState(new BrowserContext.StorageStateOptions()
                        .setPath(pwBase.getStoragePath(account.getUserId(), "INDEED")));
            }

            browser.close();
            log.info("Indeed login validation result: {} (url={})", success, finalUrl);
            return success;

        } catch (Exception e) {
            log.error("Indeed login validation error: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public List<Job> searchJobs(String keyword, String location, Integer yearsOfExp) {
        log.info("Searching Indeed jobs for: {} in {}", keyword, location);
        List<Job> results = new ArrayList<>();
        try (Playwright playwright = Playwright.create()) {
            Browser browser = playwright.chromium().launch(pwBase.getLaunchOptions());
            BrowserContext context = browser.newContext(pwBase.getContextOptions());
            context.addInitScript("Object.defineProperty(navigator, 'webdriver', {get: () => undefined})");
            Page page = context.newPage();

            // Indeed public job search URL
            String encodedKeyword = java.net.URLEncoder.encode(keyword, java.nio.charset.StandardCharsets.UTF_8);
            String encodedLocation = java.net.URLEncoder.encode(location, java.nio.charset.StandardCharsets.UTF_8);
            String searchUrl = String.format(
                    "https://in.indeed.com/jobs?q=%s&l=%s&sort=date",
                    encodedKeyword, encodedLocation);

            page.navigate(searchUrl);
            page.waitForLoadState(LoadState.NETWORKIDLE);
            pwBase.randomDelay();

            // Indeed 2024 job card selectors
            String[] cardSelectors = {
                    ".job_seen_beacon",
                    "[data-testid='slider_item']",
                    ".resultContent",
                    ".tapItem"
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
                    String title = card.locator("h2.jobTitle span, [data-testid='jobTitle'] span, .jcs-JobTitle span")
                            .first().innerText().trim();
                    String company = card.locator("[data-testid='company-name'], .companyName, .company").first()
                            .innerText().trim();
                    String loc = card.locator("[data-testid='text-location'], .companyLocation").first().innerText()
                            .trim();
                    String jobKey = card.getAttribute("data-jk");
                    String url = jobKey != null
                            ? "https://in.indeed.com/viewjob?jk=" + jobKey
                            : card.locator("a[href*='viewjob'], a[href*='/rc/clk']").first().getAttribute("href");

                    if (title.isEmpty())
                        continue;

                    results.add(Job.builder()
                            .title(title)
                            .company(company)
                            .location(loc)
                            .jobUrl(url != null ? (url.startsWith("http") ? url : "https://in.indeed.com" + url) : "")
                            .source(Job.JobSource.INDEED)
                            .postedDate(LocalDateTime.now())
                            .isActive(true)
                            .build());
                } catch (Exception ignored) {
                }
            }
            browser.close();
            log.info("Found {} Indeed jobs for keyword={}", results.size(), keyword);
        } catch (Exception e) {
            log.error("Indeed job search failed: {}", e.getMessage());
        }
        return results;
    }

    @Override
    public Map<String, Object> applyToJob(String jobUrl, String resumePath, String coverLetter) {
        // Full apply logic is in IndeedAutoApplyService
        return Map.of("status", "REDIRECT", "message", "Use IndeedAutoApplyService for full apply automation.");
    }

    @Override
    public PlatformAccount.PlatformName getPlatformName() {
        return PlatformAccount.PlatformName.INDEED;
    }
}
