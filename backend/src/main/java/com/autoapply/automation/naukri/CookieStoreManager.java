package com.autoapply.automation.naukri;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.Cookie;
import org.openqa.selenium.WebDriver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.Date;
import java.util.List;

@Component
@Slf4j
public class CookieStoreManager {

    private final ObjectMapper objectMapper = new ObjectMapper();

    public void saveCookies(String userId, List<Cookie> cookies) {
        Path target = resolvePath(userId);
        try {
            Files.createDirectories(target.getParent());
            List<StoredCookie> payload = cookies.stream().map(StoredCookie::from).toList();
            objectMapper.writeValue(target.toFile(), payload);
        } catch (IOException e) {
            log.warn("Failed to save Naukri cookies for user {}: {}", userId, e.getMessage());
        }
    }

    public boolean loadCookies(String userId, WebDriver driver, String bootstrapUrl) {
        Path target = resolvePath(userId);
        if (!Files.exists(target)) {
            return false;
        }

        try {
            List<StoredCookie> stored = objectMapper.readValue(target.toFile(), new TypeReference<>() {});
            driver.get(bootstrapUrl);
            int imported = 0;
            for (StoredCookie cookie : stored) {
                if (cookie.expiryEpochSeconds != null && cookie.expiryEpochSeconds <= Instant.now().getEpochSecond()) {
                    continue;
                }
                try {
                    driver.manage().addCookie(cookie.toSeleniumCookie());
                    imported++;
                } catch (Exception ignored) {
                }
            }
            return imported > 0;
        } catch (IOException e) {
            log.warn("Failed to load Naukri cookies for user {}: {}", userId, e.getMessage());
            return false;
        }
    }

    public void clearCookies(String userId) {
        Path target = resolvePath(userId);
        try {
            Files.deleteIfExists(target);
        } catch (IOException ignored) {
        }
    }

    private Path resolvePath(String userId) {
        return Paths.get("sessions", "naukri", "user_" + userId + "_cookies.json");
    }

    private static final class StoredCookie {
        public String name;
        public String value;
        public String domain;
        public String path;
        public Boolean secure;
        public Boolean httpOnly;
        public Long expiryEpochSeconds;

        private static StoredCookie from(Cookie cookie) {
            StoredCookie stored = new StoredCookie();
            stored.name = cookie.getName();
            stored.value = cookie.getValue();
            stored.domain = cookie.getDomain();
            stored.path = cookie.getPath();
            stored.secure = cookie.isSecure();
            stored.httpOnly = cookie.isHttpOnly();
            stored.expiryEpochSeconds = cookie.getExpiry() == null ? null : cookie.getExpiry().toInstant().getEpochSecond();
            return stored;
        }

        private Cookie toSeleniumCookie() {
            return new Cookie(
                    name,
                    value,
                    domain,
                    path,
                    expiryEpochSeconds == null ? null : Date.from(Instant.ofEpochSecond(expiryEpochSeconds)),
                    Boolean.TRUE.equals(secure),
                    Boolean.TRUE.equals(httpOnly),
                    null
            );
        }
    }
}
