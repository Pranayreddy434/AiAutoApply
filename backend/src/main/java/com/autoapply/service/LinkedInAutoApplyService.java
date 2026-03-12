package com.autoapply.service;

import com.autoapply.automation.PlaywrightBase;
import com.autoapply.model.PlatformAccount;
import com.autoapply.repository.PlatformAccountRepository;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.LoadState;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class LinkedInAutoApplyService {

    private final PlatformAccountRepository platformAccountRepository;
    private final EncryptionService encryptionService;
    private final PlaywrightBase pwBase;
    private final AutoApplyQuestionService autoApplyQuestionService;

    public Map<String, Object> autoApply(String userId, String jobUrl) {
        return autoApply(userId, jobUrl, Map.of());
    }

    public Map<String, Object> autoApply(String userId, String jobUrl, Map<String, String> answers) {
        PlatformAccount account = platformAccountRepository
                .findByUserIdAndPlatformName(userId, PlatformAccount.PlatformName.LINKEDIN)
                .orElse(null);

        if (account == null) {
            return Map.of("status", "ERROR", "message", "LinkedIn account not connected.");
        }

        String email = account.getUsername();
        String password = encryptionService.decrypt(account.getEncryptedPassword());
        autoApplyQuestionService.saveAnswers(userId, PlatformAccount.PlatformName.LINKEDIN, answers);

        log.info("Starting LinkedIn auto-apply for job: {}", jobUrl);

        try (Playwright playwright = Playwright.create()) {
            Browser browser = playwright.chromium().launch(pwBase.getLaunchOptions());
            BrowserContext context = browser.newContext(pwBase.getContextOptionsWithSession(userId, "LINKEDIN"));
            context.setDefaultTimeout(60000);
            context.setDefaultNavigationTimeout(60000);
            context.addInitScript(pwBase.getStealthInitScript());

            Page page = context.newPage();

            ensureLoggedIn(page, context, userId, email, password);

            log.info("Navigating to LinkedIn job: {}", jobUrl);
            pwBase.navigateRobustly(page, jobUrl);
            pwBase.randomDelay();

            String jobTitle = page.title();

            // ROBUST APPLY BUTTON STRATEGY
            String[] applyButtonSelectors = {
                "button.jobs-apply-button",
                "button:has-text('Easy Apply')",
                "button[aria-label*='Easy Apply']",
                "button:has-text('Apply')",
                ".jobs-s-apply button"
            };

            Locator applyBtn = null;
            for (String selector : applyButtonSelectors) {
                Locator currentLocator = page.locator(selector).first();
                if (currentLocator.isVisible()) {
                    applyBtn = currentLocator;
                    break;
                }
            }

            if (applyBtn == null) {
                log.warn("LinkedIn apply button not found after checking all selectors.");
                browser.close();
                return Map.of("status", "EXTERNAL_APPLY", "message", "Easy Apply not available.");
            }

            try {
                applyBtn.waitFor(new Locator.WaitForOptions().setTimeout(25000));
                applyBtn.scrollIntoViewIfNeeded();
                
                page.waitForTimeout(1500 + (long)(Math.random() * 2000));
                
                applyBtn.hover();
                applyBtn.click();
                log.info("LinkedIn apply button clicked");
            } catch (Exception e) {
                log.warn("LinkedIn apply button not found: {}", e.getMessage());
                browser.close();
                return Map.of("status", "EXTERNAL_APPLY", "message", "Easy Apply not available.");
            }

            // Handle Easy Apply Modal
            ModalResult modalResult = handleLinkedInEasyApplyModal(page, userId);
            
            if (modalResult.questionsRequired()) {
                browser.close();
                return Map.of(
                    "status", "MANUAL_APPLY_REQUIRED",
                    "url", jobUrl,
                    "platform", "LINKEDIN",
                    "message", "LinkedIn easy apply requires additional information. Please apply manually once to save these answers.",
                    "questions", modalResult.questions());
            }

            browser.close();
            return Map.of(
                    "status", "SUCCESS",
                    "message", modalResult.message().isEmpty() ? "Applied successfully" : modalResult.message(),
                    "jobTitle", jobTitle);
        } catch (Exception e) {
            log.error("LinkedIn apply error: {}", e.getMessage(), e);
            return Map.of("status", "ERROR", "message", "Auto-apply error: " + e.getMessage());
        }
    }

    private void ensureLoggedIn(Page page, BrowserContext context, String userId, String email, String password) {
        log.info("Checking LinkedIn session...");
        pwBase.navigateRobustly(page, "https://www.linkedin.com/jobs/");
        pwBase.randomDelay();

        String currentUrl = page.url();
        boolean needLogin = currentUrl.contains("login")
                || currentUrl.contains("checkpoint")
                || currentUrl.contains("authwall")
                || isAnyVisible(page, "input#username", "input[name='session_key']", "input#password");

        if (!needLogin) {
            log.info("LinkedIn session active.");
            return;
        }

        log.info("LinkedIn login required...");
        pwBase.navigateRobustly(page, "https://www.linkedin.com/login");
        pwBase.randomDelay();

        try {
            pwBase.humanType(page, "input#username", email);
            pwBase.humanType(page, "input#password", password);
            page.click("button[type='submit']");
        } catch (Exception e) {
            pwBase.humanType(page, "input[name='session_key']", email);
            pwBase.humanType(page, "input[name='session_password']", password);
            page.click("button[type='submit']");
        }

        waitForLoginResolution(page);
        pwBase.randomDelay();

        currentUrl = page.url();
        if (currentUrl.contains("login") || currentUrl.contains("checkpoint") || currentUrl.contains("authwall")
                || isAnyVisible(page, "input#username", "input[name='session_key']", "input#password")) {
            throw new IllegalStateException("LinkedIn login failed or requires checkpoint verification");
        }

        context.storageState(new BrowserContext.StorageStateOptions()
                .setPath(pwBase.getStoragePath(userId, "LINKEDIN")));
    }

    private void waitForLoginResolution(Page page) {
        for (int i = 0; i < 10; i++) {
            pwBase.waitForPageReady(page, 1500);
            String currentUrl = page.url();
            if (!currentUrl.contains("login")
                    && !currentUrl.contains("checkpoint")
                    && !currentUrl.contains("authwall")
                    && !isAnyVisible(page, "input#username", "input[name='session_key']", "input#password")) {
                return;
            }
            page.waitForTimeout(750);
        }
    }

    private boolean isAnyVisible(Page page, String... selectors) {
        for (String selector : selectors) {
            try {
                if (page.locator(selector).first().isVisible()) {
                    return true;
                }
            } catch (Exception ignored) {
            }
        }
        return false;
    }

    private ModalResult handleLinkedInEasyApplyModal(Page page, String userId) {
        try {
            for (int step = 0; step < 10; step++) {
                AutoApplyQuestionService.QuestionFillResult questionResult =
                        autoApplyQuestionService.fillKnownAnswers(page, userId, PlatformAccount.PlatformName.LINKEDIN);
                if (questionResult.hasMissingQuestions()) {
                    return ModalResult.questions(questionResult.missingQuestions());
                }

                Locator submitBtn = page.locator("button:has-text('Submit application'), button[aria-label*='Submit']").first();
                if (submitBtn.isVisible()) {
                    submitBtn.click();
                    return ModalResult.success("Application submitted on LinkedIn");
                }

                Locator nextBtn = page.locator("button:has-text('Next'), button:has-text('Review'), button:has-text('Continue')").first();
                if (nextBtn.isVisible()) {
                    nextBtn.click();
                    pwBase.randomDelay();
                } else {
                    break;
                }
            }
        } catch (Exception e) {
            log.warn("LinkedIn modal error: {}", e.getMessage());
        }
        return ModalResult.success("");
    }

    private record ModalResult(String message, java.util.List<AutoApplyQuestionService.QuestionPrompt> questions) {
        static ModalResult success(String message) {
            return new ModalResult(message, java.util.List.of());
        }

        static ModalResult questions(java.util.List<AutoApplyQuestionService.QuestionPrompt> questions) {
            return new ModalResult("", questions);
        }

        boolean questionsRequired() {
            return questions != null && !questions.isEmpty();
        }
    }
}
