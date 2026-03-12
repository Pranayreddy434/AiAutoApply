package com.autoapply.automation.naukri;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class LoginManager {

    private static final String PROFILE_URL = "https://www.naukri.com/mnjuser/profile";
    private static final String LOGIN_URL = "https://www.naukri.com/nlogin/login";

    private final CookieStoreManager cookieStoreManager;
    private final NaukriHumanBehavior humanBehavior;

    public boolean ensureLoggedIn(WebDriver driver, String userId, String email, String password) {
        if (reuseSavedSession(driver, userId)) {
            return true;
        }
        return performLogin(driver, userId, email, password);
    }

    public boolean performLogin(WebDriver driver, String userId, String email, String password) {
        try {
            driver.get(LOGIN_URL);
            humanBehavior.randomPause(1500, 2600);

            WebElement emailField = firstVisible(driver, List.of(
                    By.cssSelector("input#usernameField"),
                    By.cssSelector("input[placeholder*='Email']"),
                    By.cssSelector("input[type='text']")));
            WebElement passwordField = firstVisible(driver, List.of(
                    By.cssSelector("input#passwordField"),
                    By.cssSelector("input[type='password']")));
            WebElement loginButton = firstVisible(driver, List.of(
                    By.cssSelector("button[type='submit']"),
                    By.cssSelector("button.blue-btn"),
                    By.xpath("//button[contains(.,'Login')]")));

            humanBehavior.typeSlowly(emailField, email);
            humanBehavior.randomPause(400, 900);
            humanBehavior.typeSlowly(passwordField, password);
            humanBehavior.randomPause(500, 1200);
            loginButton.click();

            waitForPostLogin(driver);
            if (!isLoggedIn(driver)) {
                return false;
            }

            cookieStoreManager.saveCookies(userId, driver.manage().getCookies().stream().toList());
            return true;
        } catch (Exception e) {
            log.warn("Naukri login failed for user {}: {}", userId, e.getMessage());
            cookieStoreManager.clearCookies(userId);
            return false;
        }
    }

    public boolean isLoggedIn(WebDriver driver) {
        String url = driver.getCurrentUrl().toLowerCase();
        if (url.contains("/nlogin/login")) {
            return false;
        }
        return url.contains("/mnjuser/") || url.contains("/homepage") || url.contains("/profile") || !url.contains("/login");
    }

    private boolean reuseSavedSession(WebDriver driver, String userId) {
        try {
            boolean loaded = cookieStoreManager.loadCookies(userId, driver, "https://www.naukri.com");
            if (!loaded) {
                return false;
            }
            driver.get(PROFILE_URL);
            humanBehavior.randomPause(1200, 2200);
            if (isLoggedIn(driver)) {
                return true;
            }
            cookieStoreManager.clearCookies(userId);
            return false;
        } catch (Exception e) {
            cookieStoreManager.clearCookies(userId);
            return false;
        }
    }

    private void waitForPostLogin(WebDriver driver) {
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(25));
        wait.until(d -> {
            String url = d.getCurrentUrl().toLowerCase();
            return !url.contains("/nlogin/login") || url.contains("mnjuser") || url.contains("homepage") || url.contains("profile");
        });
        humanBehavior.randomPause(1200, 2200);
    }

    private WebElement firstVisible(WebDriver driver, List<By> locators) {
        for (By locator : locators) {
            try {
                return new WebDriverWait(driver, Duration.ofSeconds(6))
                        .until(ExpectedConditions.visibilityOfElementLocated(locator));
            } catch (TimeoutException ignored) {
            }
        }
        throw new IllegalStateException("Required Naukri element not found");
    }
}
