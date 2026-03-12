package com.autoapply.automation.naukri;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class JobApplyExecutor {

    private final NaukriHumanBehavior humanBehavior;

    public Map<String, Object> apply(WebDriver driver) {
        try {
            WebElement applyButton = firstPresent(driver, List.of(
                    By.xpath("//button[contains(.,'Apply on company site')]"),
                    By.xpath("//button[contains(.,'Apply')]"),
                    By.xpath("//a[contains(.,'Apply')]"),
                    By.cssSelector("button[class*='apply']")
            ));

            if (applyButton == null) {
                return Map.of("status", "ALREADY_APPLIED_OR_EXPIRED", "message", "Apply button not found or job already applied.");
            }

            humanBehavior.randomPause(900, 1800);
            applyButton.click();
            humanBehavior.randomPause(1500, 2500);

            if (containsAny(driver, "Apply on company site", "company site", "external")) {
                return Map.of("status", "EXTERNAL_APPLY", "message", "Naukri redirected to external apply flow.");
            }

            WebElement submitButton = firstPresent(driver, List.of(
                    By.xpath("//button[contains(.,'Submit')]"),
                    By.xpath("//button[contains(.,'Apply')]"),
                    By.xpath("//button[contains(.,'Continue')]")
            ));
            if (submitButton != null) {
                submitButton.click();
                humanBehavior.randomPause(1200, 2200);
            }

            if (containsAny(driver, "Applied Successfully", "already applied", "application submitted")) {
                return Map.of("status", "SUCCESS", "message", "Applied successfully on Naukri.");
            }

            if (containsAny(driver, "question", "Notice period", "Current salary", "Expected salary")) {
                return Map.of("status", "MANUAL_APPLY_REQUIRED", "message", "Additional questions are required for this Naukri job.");
            }

            return Map.of("status", "SUCCESS", "message", "Apply flow executed on Naukri.");
        } catch (Exception e) {
            log.warn("Naukri apply execution failed: {}", e.getMessage());
            return Map.of("status", "ERROR", "message", "Naukri apply execution failed: " + e.getMessage());
        }
    }

    private boolean containsAny(WebDriver driver, String... phrases) {
        String source = driver.getPageSource().toLowerCase();
        for (String phrase : phrases) {
            if (source.contains(phrase.toLowerCase())) {
                return true;
            }
        }
        return false;
    }

    private WebElement firstPresent(WebDriver driver, List<By> locators) {
        for (By locator : locators) {
            List<WebElement> found = driver.findElements(locator);
            if (!found.isEmpty() && found.get(0).isDisplayed()) {
                return found.get(0);
            }
        }
        return null;
    }
}
