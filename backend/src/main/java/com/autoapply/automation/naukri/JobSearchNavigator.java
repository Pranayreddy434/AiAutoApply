package com.autoapply.automation.naukri;

import com.autoapply.model.Job;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
@Slf4j
public class JobSearchNavigator {

    private final NaukriHumanBehavior humanBehavior;

    public List<Job> searchJobs(WebDriver driver, String keyword, String location, Integer yearsOfExp) {
        driver.get(buildSearchUrl(keyword, location, yearsOfExp));
        humanBehavior.randomPause(1800, 3200);
        humanBehavior.scrollPage(driver, 5);

        List<WebElement> cards = findJobCards(driver);
        List<Job> jobs = new ArrayList<>();
        int limit = Math.min(cards.size(), 25);
        for (int i = 0; i < limit; i++) {
            try {
                WebElement card = findJobCards(driver).get(i);
                Job job = extractJobFromCard(driver, card);
                if (job != null) {
                    jobs.add(job);
                }
            } catch (Exception e) {
                log.debug("Failed to capture Naukri card {}: {}", i, e.getMessage());
            }
        }
        return jobs;
    }

    public JobDetailsResult openJobFromSearch(WebDriver driver, String keyword, String location, Integer yearsOfExp,
                                              String title, String company) {
        driver.get(buildSearchUrl(keyword, location, yearsOfExp));
        humanBehavior.randomPause(1500, 2600);
        humanBehavior.scrollPage(driver, 3);

        List<WebElement> cards = findJobCards(driver);
        for (int i = 0; i < Math.min(cards.size(), 15); i++) {
            try {
                WebElement card = findJobCards(driver).get(i);
                String cardTitle = safeText(findFirst(card, List.of(By.cssSelector("a.title"), By.cssSelector("[class*='title']"))));
                String cardCompany = safeText(findFirst(card, List.of(By.cssSelector(".comp-name"), By.cssSelector("[class*='company']"))));
                if (!matches(cardTitle, title) || !matches(cardCompany, company)) {
                    continue;
                }

                WebElement clickable = findFirst(card, List.of(By.cssSelector("a.title"), By.cssSelector("a[href*='job-listings']")));
                String href = clickable.getAttribute("href");
                ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'});", clickable);
                humanBehavior.randomPause(500, 1200);
                clickable.click();
                humanBehavior.randomPause(1600, 2800);

                if (isRedirectedToHomepage(driver)) {
                    return new JobDetailsResult(false, href, null, null);
                }

                String currentUrl = driver.getCurrentUrl();
                return new JobDetailsResult(true, normalizeJobLink(currentUrl), extractJobId(currentUrl), extractJobDescription(driver));
            } catch (Exception e) {
                log.debug("Failed to open Naukri job from search result {}: {}", i, e.getMessage());
            }
        }
        return new JobDetailsResult(false, null, null, null);
    }

    public boolean isRedirectedToHomepage(WebDriver driver) {
        String url = driver.getCurrentUrl().toLowerCase();
        return url.contains("/homepage") || url.contains("/dashboard") || url.contains("/mnjuser/");
    }

    private Job extractJobFromCard(WebDriver driver, WebElement card) {
        WebElement link = findFirst(card, List.of(By.cssSelector("a.title"), By.cssSelector("a[href*='job-listings']")));
        String title = safeText(link);
        if (title.isBlank()) {
            return null;
        }
        String company = safeText(findFirst(card, List.of(By.cssSelector(".comp-name"), By.cssSelector("[class*='company']"))));
        String location = safeText(findFirst(card, List.of(By.cssSelector(".locWdth"), By.cssSelector("[class*='location']"))));
        String posted = safeText(findFirst(card, List.of(By.cssSelector(".job-post-day"), By.cssSelector("[class*='posted']"))));
        String href = link.getAttribute("href");

        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'});", link);
        humanBehavior.randomPause(350, 900);
        link.click();
        humanBehavior.randomPause(1200, 2200);

        String finalUrl = isRedirectedToHomepage(driver) ? normalizeJobLink(href) : normalizeJobLink(driver.getCurrentUrl());
        String description = extractJobDescription(driver);

        driver.navigate().back();
        humanBehavior.randomPause(1000, 1800);

        return Job.builder()
                .title(title)
                .company(company)
                .location(location)
                .description(description)
                .jobUrl(finalUrl)
                .postedTimeText(posted)
                .postedDate(LocalDateTime.now())
                .source(Job.JobSource.NAUKRI)
                .isActive(true)
                .build();
    }

    private List<WebElement> findJobCards(WebDriver driver) {
        for (By selector : List.of(By.cssSelector(".srp-jobtuple-wrapper"), By.cssSelector(".cust-job-tuple"), By.cssSelector("[data-job-id]"))) {
            List<WebElement> found = driver.findElements(selector);
            if (!found.isEmpty()) {
                return found;
            }
        }
        return List.of();
    }

    private String extractJobDescription(WebDriver driver) {
        for (By selector : List.of(By.cssSelector(".styles_JDC__dang-inner-html__h0K4t"), By.cssSelector(".dang-inner-html"), By.cssSelector(".jd-desc"), By.cssSelector("[class*='job-desc']"))) {
            List<WebElement> found = driver.findElements(selector);
            if (!found.isEmpty()) {
                String text = safeText(found.get(0));
                if (!text.isBlank()) {
                    return text;
                }
            }
        }
        return "";
    }

    private String buildSearchUrl(String keyword, String location, Integer yearsOfExp) {
        String query = URLEncoder.encode(keyword, StandardCharsets.UTF_8);
        String loc = location == null || location.isBlank() ? "India" : location;
        String url = "https://www.naukri.com/jobs-in-india?k=" + query + "&l=" + URLEncoder.encode(loc, StandardCharsets.UTF_8);
        if (yearsOfExp != null) {
            url += "&experience=" + yearsOfExp;
        }
        return url;
    }

    private WebElement findFirst(WebElement root, List<By> locators) {
        for (By locator : locators) {
            List<WebElement> found = root.findElements(locator);
            if (!found.isEmpty()) {
                return found.get(0);
            }
        }
        throw new IllegalStateException("Naukri element not found");
    }

    private String safeText(WebElement element) {
        return element == null ? "" : Optional.ofNullable(element.getText()).orElse("").trim();
    }

    private boolean matches(String left, String right) {
        if (right == null || right.isBlank()) {
            return true;
        }
        String l = left == null ? "" : left.toLowerCase();
        String r = right.toLowerCase();
        return l.contains(r) || r.contains(l);
    }

    private String normalizeJobLink(String url) {
        if (url == null || url.isBlank()) {
            return "";
        }
        String lower = url.toLowerCase();
        if (lower.contains("job-listings") && !lower.contains("/homepage")) {
            return url;
        }
        String jobId = extractJobId(url);
        return jobId == null ? url : "https://www.naukri.com/job-listings-" + jobId;
    }

    private String extractJobId(String url) {
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("(\\d{8,})").matcher(url == null ? "" : url);
        return matcher.find() ? matcher.group(1) : null;
    }

    public record JobDetailsResult(boolean opened, String url, String jobId, String description) {
    }
}
