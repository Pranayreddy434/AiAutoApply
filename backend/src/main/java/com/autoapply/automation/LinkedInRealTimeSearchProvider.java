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
public class LinkedInRealTimeSearchProvider implements RealTimeJobSearchProvider {

    private final PlaywrightBase pwBase;

    @Override
    public PlatformAccount.PlatformName getPlatformName() {
        return PlatformAccount.PlatformName.LINKEDIN;
    }

    @Override
    public List<Job> searchJobs(String userId, String keyword, String location, Integer yearsOfExp) {
        List<Job> jobs = new ArrayList<>();
        String searchUrl = "https://www.linkedin.com/jobs/search/?keywords="
                + URLEncoder.encode(keyword, StandardCharsets.UTF_8)
                + "&location=" + URLEncoder.encode(location, StandardCharsets.UTF_8)
                + "&sortBy=DD"
                + "&f_TPR=r86400"; // Past 24 hours

        if (yearsOfExp != null) {
            String expLevel = yearsOfExp <= 1 ? "2" : (yearsOfExp <= 3 ? "3" : "4");
            searchUrl += "&f_E=" + expLevel;
        }

        try (Playwright playwright = Playwright.create()) {
            Browser browser = playwright.chromium().launch(pwBase.getLaunchOptions());
            BrowserContext context = browser.newContext(pwBase.getContextOptionsWithSession(userId, "LINKEDIN"));
            context.setDefaultTimeout(60000);
            context.setDefaultNavigationTimeout(60000);
            context.addInitScript(pwBase.getStealthInitScript());

            Page page = context.newPage();
            log.info("Navigating to LinkedIn search: {}", searchUrl);
            pwBase.navigateRobustly(page, searchUrl);
            
            try {
                page.waitForSelector(".jobs-search-results-list, .scaffold-layout__list-container", new Page.WaitForSelectorOptions().setTimeout(20000));
            } catch (Exception e) {
                log.warn("LinkedIn search results did not load in time: {}", e.getMessage());
            }

            infiniteScroll(page, 5);

            Locator cards = page.locator(".jobs-search-results__list-item, .scaffold-layout__list-item, .jobs-search-results-list__list-item");
            int count = Math.min(cards.count(), 40);
            log.info("Found {} LinkedIn job cards", count);

            for (int i = 0; i < count; i++) {
                try {
                    Locator card = cards.nth(i);
                    String title = text(card, ".job-card-list__title, .base-search-card__title, a[href*='/jobs/view/']");
                    String company = text(card, ".job-card-container__company-name, .base-search-card__subtitle");
                    String loc = text(card, ".job-card-container__metadata-item, .job-search-card__location");
                    String postedTime = text(card, "time, .job-search-card__listdate");
                    String jobUrl = attr(card, "a[href*='/jobs/view/']", "href");

                    if (jobUrl == null || title.isBlank()) {
                        continue;
                    }

                    // Clean URL
                    if (jobUrl.contains("?")) {
                        jobUrl = jobUrl.substring(0, jobUrl.indexOf("?"));
                    }

                    jobs.add(Job.builder()
                            .title(title)
                            .company(company)
                            .location(loc)
                            .jobUrl(jobUrl)
                            .postedDate(LocalDateTime.now())
                            .postedTimeText(postedTime)
                            .source(Job.JobSource.LINKEDIN)
                            .isActive(true)
                            .build());
                } catch (Exception e) {
                    log.debug("Error extracting LinkedIn job: {}", e.getMessage());
                }
            }
            browser.close();
        } catch (Exception e) {
            log.error("LinkedIn real-time search failed: {}", e.getMessage(), e);
        }
        return jobs;
    }

    private void infiniteScroll(Page page, int cycles) {
        for (int i = 0; i < cycles; i++) {
            page.evaluate("window.scrollBy(0, 800)");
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
