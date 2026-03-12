package com.autoapply.service;

import com.autoapply.automation.PlaywrightBase;
import com.autoapply.model.PlatformAccount;
import com.autoapply.repository.PlatformAccountRepository;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class IndeedAutoApplyService {

    private final PlatformAccountRepository platformAccountRepository;
    private final EncryptionService encryptionService;
    private final PlaywrightBase pwBase;
    private final AutoApplyQuestionService autoApplyQuestionService;

    public Map<String, Object> autoApply(String userId, String jobUrl) {
        return autoApply(userId, jobUrl, Map.of());
    }

    public Map<String, Object> autoApply(String userId, String jobUrl, Map<String, String> answers) {
        PlatformAccount account = platformAccountRepository
                .findByUserIdAndPlatformName(userId, PlatformAccount.PlatformName.INDEED)
                .orElse(null);

        if (account == null) {
            return Map.of("status", "ERROR", "message", "Indeed account not connected.");
        }

        String email = account.getUsername();
        String password = encryptionService.decrypt(account.getEncryptedPassword());
        autoApplyQuestionService.saveAnswers(userId, PlatformAccount.PlatformName.INDEED, answers);

        log.info("Starting Indeed auto-apply for job: {}", jobUrl);

        try (Playwright playwright = Playwright.create()) {
            Browser browser = playwright.chromium().launch(pwBase.getLaunchOptions());
            BrowserContext context = browser.newContext(pwBase.getContextOptionsWithSession(userId, "INDEED"));
            context.setDefaultTimeout(60000);
            context.setDefaultNavigationTimeout(60000);
            context.addInitScript(pwBase.getStealthInitScript());

            Page page = context.newPage();

            ensureLoggedIn(page, context, userId, email, password);

            log.info("Navigating to Indeed job: {}", jobUrl);
            pwBase.navigateRobustly(page, jobUrl);
            pwBase.waitForPageReady(page, 5000);

            String jobTitle = page.title();

            // ROBUST APPLY BUTTON STRATEGY
            Locator applyBtn = page.locator(
                "button:has-text('Apply now'), " +
                "button:has-text('Apply'), " +
                "a:has-text('Apply'), " +
                "button[class*='apply'], " +
                "[data-testid='applyButton']"
            );

            try {
                applyBtn.first().waitFor(new Locator.WaitForOptions().setTimeout(25000));
                applyBtn.first().scrollIntoViewIfNeeded();
                
                page.waitForTimeout(1500 + (long)(Math.random() * 2000));
                
                applyBtn.first().hover();
                applyBtn.first().click();
                log.info("Indeed apply button clicked");
            } catch (Exception e) {
                log.warn("Indeed apply button not found: {}", e.getMessage());
                browser.close();
                return Map.of("status", "EXTERNAL_APPLY", "message", "Indeed Easy Apply not available.");
            }

            // Handle Questions
            AutoApplyQuestionService.QuestionFillResult questionResult =
                    autoApplyQuestionService.fillKnownAnswers(page, userId, PlatformAccount.PlatformName.INDEED);
            
            if (questionResult.hasMissingQuestions()) {
                browser.close();
                return Map.of(
                    "status", "MANUAL_APPLY_REQUIRED",
                    "url", jobUrl,
                    "platform", "INDEED",
                    "message", "Indeed requires additional information for the first time. Please apply manually to save these answers.",
                    "questions", questionResult.missingQuestions());
            }

            // Verify success
            String successMessage = detectSuccessMessage(page, "Successfully applied on Indeed");
            browser.close();
            
            return Map.of(
                    "status", "SUCCESS",
                    "message", successMessage,
                    "jobTitle", jobTitle);
        } catch (com.microsoft.playwright.PlaywrightException pe) {
             log.error("Indeed Playwright error: {}", pe.getMessage());
             return Map.of("status", "ERROR", "message", "Browser error: " + pe.getMessage());
        } catch (Exception e) {
            log.error("Indeed apply error: {}", e.getMessage(), e);
            return Map.of("status", "ERROR", "message", "Auto-apply error: " + e.getMessage());
        }
    }

    private void ensureLoggedIn(Page page, BrowserContext context, String userId, String email, String password) {
        log.info("Checking Indeed session...");
        pwBase.navigateRobustly(page, "https://secure.indeed.com/account/details");

        String currentUrl = page.url();
        boolean needLogin = currentUrl.contains("login")
                || currentUrl.contains("captcha")
                || currentUrl.contains("challenge");

        if (!needLogin) {
            log.info("Indeed session active.");
            return;
        }

        log.info("Indeed login required...");
        pwBase.navigateRobustly(page, "https://secure.indeed.com/account/login");

        fillFirstVisible(page, email,
                "input[type='email']",
                "input[name='__email']",
                "input[placeholder*='Email']");

        clickSubmit(page);
        pwBase.waitForPageReady(page, 4000);

        fillFirstVisible(page, password,
                "input[type='password']",
                "input[name='__password']");

        clickSubmit(page);
        pwBase.waitForPageReady(page, 4000);

        currentUrl = page.url();
        if (currentUrl.contains("login") || currentUrl.contains("captcha") || currentUrl.contains("challenge")) {
            throw new IllegalStateException("Indeed login failed.");
        }

        context.storageState(new BrowserContext.StorageStateOptions()
                .setPath(pwBase.getStoragePath(userId, "INDEED")));
    }

    private void fillFirstVisible(Page page, String value, String... selectors) {
        for (String selector : selectors) {
            try {
                Locator locator = page.locator(selector).first();
                if (!locator.isVisible()) {
                    continue;
                }
                pwBase.humanType(page, selector, value);
                return;
            } catch (Exception ignored) {
            }
        }
        throw new IllegalStateException("Required Indeed input field not found.");
    }

    private void clickSubmit(Page page) {
        try {
            page.click("button[type='submit'], input[type='submit']");
        } catch (Exception e) {
            page.keyboard().press("Enter");
        }
    }

    private String detectSuccessMessage(Page page, String defaultMessage) {
        try {
            page.waitForSelector(
                    "[class*='success'], [class*='thank'], [class*='confirm'], :has-text('Application submitted')",
                    new Page.WaitForSelectorOptions().setTimeout(5000));
            String message = page.locator(
                    "[class*='success'], [class*='thank'], [class*='confirm'], :has-text('Application submitted')")
                    .first()
                    .textContent();
            return message == null || message.isBlank() ? defaultMessage : message.trim();
        } catch (Exception ignored) {
            return defaultMessage;
        }
    }
}
