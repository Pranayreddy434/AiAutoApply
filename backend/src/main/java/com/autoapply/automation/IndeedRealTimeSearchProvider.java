package com.autoapply.automation;

import com.autoapply.model.Job;
import com.autoapply.model.PlatformAccount;
import com.microsoft.playwright.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class IndeedRealTimeSearchProvider implements RealTimeJobSearchProvider {

    private final PlaywrightBase pwBase;

    @Override
    public PlatformAccount.PlatformName getPlatformName() {
        return PlatformAccount.PlatformName.INDEED;
    }

    @Override
    public List<Job> searchJobs(String userId, String keyword, String location, Integer yearsOfExp) {
        List<Job> jobs = new ArrayList<>();
        String searchUrl = "https://in.indeed.com/jobs?q=" + URLEncoder.encode(keyword, StandardCharsets.UTF_8)
                + "&l=" + URLEncoder.encode(location, StandardCharsets.UTF_8)
                + "&sort=date"
                + "&fromage=1"; // Past 24 hours

        try (Playwright playwright = Playwright.create()) {
            Browser browser = playwright.chromium().launch(pwBase.getLaunchOptions());
            BrowserContext context = browser.newContext(pwBase.getContextOptionsWithSession(userId, "INDEED"));
            context.setDefaultTimeout(60000);
            context.setDefaultNavigationTimeout(60000);
            context.addInitScript(pwBase.getStealthInitScript());

            Page page = context.newPage();
            log.info("Navigating to Indeed search: {}", searchUrl);
            pwBase.navigateRobustly(page, searchUrl);
            
            try {
                page.waitForSelector(".job_seen_beacon, #mosaic-provider-jobcards", new Page.WaitForSelectorOptions().setTimeout(20000));
            } catch (Exception e) {
                log.warn("Indeed search results did not load in time: {}", e.getMessage());
            }

            infiniteScroll(page, 5);

            Locator cards = page.locator(".job_seen_beacon, [data-testid='slider_item']");
            int count = Math.min(cards.count(), 40);
            log.info("Found {} Indeed job cards", count);

            for (int i = 0; i < count; i++) {
                try {
                    Locator card = cards.nth(i);
                    String title = text(card, "h2.jobTitle, [data-testid='jobTitle']");
                    String company = text(card, "[data-testid='company-name'], .companyName");
                    String loc = text(card, "[data-testid='text-location'], .companyLocation");
                    String postedTime = text(card, "span.date, .metadataContainer");
                    String jobUrl = attr(card, "a[href*='viewjob']", "href");

                    if (jobUrl != null && jobUrl.startsWith("/")) {
                        jobUrl = "https://in.indeed.com" + jobUrl;
                    }
                    if (jobUrl == null || title.isBlank()) {
                        continue;
                    }

                    // Remove query params from jobUrl
                    if (jobUrl.contains("&vjk=")) {
                        jobUrl = jobUrl.substring(0, jobUrl.indexOf("&vjk="));
                    } else if (jobUrl.contains("?vjk=")) {
                        jobUrl = jobUrl.substring(0, jobUrl.indexOf("?vjk="));
                    }

                    jobs.add(Job.builder()
                            .title(title)
                            .company(company)
                            .location(loc)
                            .jobUrl(jobUrl)
                            .postedDate(LocalDateTime.now())
                            .postedTimeText(postedTime)
                            .source(Job.JobSource.INDEED)
                            .isActive(true)
                            .build());
                } catch (Exception e) {
                    log.debug("Error extracting Indeed job: {}", e.getMessage());
                }
            }
            browser.close();
        } catch (Exception e) {
            log.error("Indeed real-time search failed: {}", e.getMessage(), e);
        }
        return jobs;
    }

    private void infiniteScroll(Page page, int cycles) {
        for (int i = 0; i < cycles; i++) {
            page.evaluate("window.scrollBy(0, 1000)");
            page.waitForTimeout(1000 + (long) (Math.random() * 1000));
        }
    }

    private String text(Locator scope, String selector) {
        try {
            return scope.locator(selector).first().innerText().trim();
        } catch (Exception e) {
            return "";
        }
    }

    private String attr(Locator scope, String selector, String name) {
        try {
            return scope.locator(selector).first().getAttribute(name);
        } catch (Exception e) {
            return null;
        }
    }
}
