package com.autoapply.automation;

import com.microsoft.playwright.*;
import com.microsoft.playwright.options.LoadState;
import com.microsoft.playwright.options.WaitUntilState;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Slf4j
public class PlaywrightBase {

    private static final double NAVIGATION_TIMEOUT_MS = 30000;

    private static final String STEALTH_INIT_SCRIPT = """
            Object.defineProperty(navigator, 'webdriver', { get: () => undefined });
            Object.defineProperty(navigator, 'languages', { get: () => ['en-US', 'en'] });
            Object.defineProperty(navigator, 'platform', { get: () => 'Win32' });
            Object.defineProperty(navigator, 'vendor', { get: () => 'Google Inc.' });
            Object.defineProperty(navigator, 'deviceMemory', { get: () => 8 });
            Object.defineProperty(navigator, 'hardwareConcurrency', { get: () => 8 });
            
            // Mock plugins
            Object.defineProperty(navigator, 'plugins', {
                get: () => [
                    { name: 'Chrome PDF Viewer', filename: 'internal-pdf-viewer' },
                    { name: 'Chrome PDF Viewer', filename: 'mhjfbmdgcfjbbpaeojofohoefgieoano' },
                    { name: 'Google Docs Offline', filename: 'internal-nacl-plugin' }
                ]
            });

            window.chrome = window.chrome || {
                runtime: {},
                loadTimes: () => ({}),
                csi: () => ({}),
                app: {}
            };
            
            // Mock WebGL
            const getParameter = WebGLRenderingContext.prototype.getParameter;
            WebGLRenderingContext.prototype.getParameter = function(parameter) {
                if (parameter === 37445) return 'Intel Inc.';
                if (parameter === 37446) return 'Intel(R) Iris(TM) Graphics 6100';
                return getParameter(parameter);
            };
            """;

    public BrowserType.LaunchOptions getLaunchOptions() {
        return new BrowserType.LaunchOptions()
                .setHeadless(true)
                .setSlowMo(25)
                .setArgs(List.of(
                        "--no-sandbox",
                        "--disable-blink-features=AutomationControlled",
                        "--disable-infobars",
                        "--disable-dev-shm-usage",
                        "--font-render-hinting=none",
                        "--window-size=1600,900"));
    }

    public Browser.NewContextOptions getContextOptions() {
        return new Browser.NewContextOptions()
                .setUserAgent(
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                .setViewportSize(1366, 768)
                .setLocale("en-US")
                .setTimezoneId("Asia/Kolkata");
    }

    /**
     * Returns the path to the session storage file for a user/platform.
     */
    public java.nio.file.Path getStoragePath(String userId, String platform) {
        java.nio.file.Path dir = java.nio.file.Paths.get("sessions");
        if (!java.nio.file.Files.exists(dir)) {
            try {
                java.nio.file.Files.createDirectories(dir);
            } catch (java.io.IOException ignored) {
            }
        }
        return dir.resolve("user_" + userId + "_" + platform.toLowerCase() + ".json");
    }

    /**
     * Returns context options with storage state if it exists.
     */
    public Browser.NewContextOptions getContextOptionsWithSession(String userId, String platform) {
        Browser.NewContextOptions options = getContextOptions();
        java.nio.file.Path sessionFile = getStoragePath(userId, platform);
        if (java.nio.file.Files.exists(sessionFile)) {
            log.info("Loading session for user={} platform={}", userId, platform);
            options.setStorageStatePath(sessionFile);
        }
        return options;
    }

    /**
     * Adds human-like random delay between 1-3 seconds.
     */
    public void randomDelay() {
        try {
            long delay = 1000 + (long) (Math.random() * 2000);
            Thread.sleep(delay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Slowly types into an input field.
     */
    public void humanType(Page page, String selector, String text) {
        page.focus(selector);
        for (char c : text.toCharArray()) {
            page.keyboard().type(String.valueOf(c));
            try {
                Thread.sleep(50 + (long) (Math.random() * 150));
            } catch (InterruptedException ignored) {
            }
        }
    }

    public String getStealthInitScript() {
        return STEALTH_INIT_SCRIPT;
    }

    public void navigateRobustly(Page page, String url) {
        try {
            page.navigate(url, new Page.NavigateOptions()
                    .setTimeout(NAVIGATION_TIMEOUT_MS)
                    .setWaitUntil(WaitUntilState.LOAD));
            waitForPageReady(page, 1000);
        } catch (PlaywrightException e) {
            log.warn("Standard navigation to {} failed, trying DOMContentLoaded: {}", url, e.getMessage());
            try {
                page.navigate(url, new Page.NavigateOptions()
                        .setTimeout(NAVIGATION_TIMEOUT_MS)
                        .setWaitUntil(WaitUntilState.DOMCONTENTLOADED));
            } catch (PlaywrightException e2) {
                log.error("Navigation fallback failed for {}: {}", url, e2.getMessage());
                throw e2;
            }
        }
    }

    public void waitForPageReady(Page page, double timeoutMs) {
        try {
            page.waitForLoadState(LoadState.DOMCONTENTLOADED, new Page.WaitForLoadStateOptions().setTimeout(timeoutMs));
        } catch (PlaywrightException ignored) {
        }

        try {
            page.waitForLoadState(LoadState.LOAD, new Page.WaitForLoadStateOptions().setTimeout(timeoutMs));
        } catch (PlaywrightException ignored) {
        }
    }
}
