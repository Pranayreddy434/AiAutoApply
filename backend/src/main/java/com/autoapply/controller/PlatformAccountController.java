package com.autoapply.controller;

import com.autoapply.model.PlatformAccount;
import com.autoapply.model.User;
import com.autoapply.repository.PlatformAccountRepository;
import com.autoapply.repository.UserRepository;
import com.autoapply.service.EncryptionService;
import com.autoapply.service.JobAutomationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/platform-accounts")
@RequiredArgsConstructor
@Tag(name = "Platform Accounts", description = "Connect and manage job platform credentials")
@Slf4j
public class PlatformAccountController {

    private final PlatformAccountRepository accountRepository;
    private final UserRepository userRepository;
    private final EncryptionService encryptionService;
    private final JobAutomationService automationService;

    @GetMapping
    @Operation(summary = "Get all connected platform accounts for current user")
    public ResponseEntity<List<PlatformAccount>> getAccounts(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(accountRepository.findByUserId(getUserId(userDetails)));
    }

    @PostMapping("/connect")
    @Operation(summary = "Connect and validate a platform account (LinkedIn, Naukri, Indeed)")
    public ResponseEntity<?> connect(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody Map<String, String> request) {

        String userId = getUserId(userDetails);
        String platform = request.get("platformName");
        String username = request.get("username");
        String password = request.get("password");

        PlatformAccount.PlatformName platformName = PlatformAccount.PlatformName.valueOf(platform.toUpperCase());

        PlatformAccount account = accountRepository.findByUserIdAndPlatformName(userId, platformName)
                .orElse(PlatformAccount.builder()
                        .userId(userId)
                        .platformName(platformName)
                        .build());

        account.setUsername(username);
        account.setEncryptedPassword(encryptionService.encrypt(password));
        account.setLastLoginStatus("VALIDATING");

        // Real-time integration: Attempt login via Playwright
        log.info("Performing real-time login validation for {} account: {}", platform, username);
        boolean isValid = automationService.validateCredentials(account);

        if (!isValid) {
            log.warn("Real-time validation failed for {} account", platform);
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Invalid " + platform + " credentials. Login failed."));
        }

        account.setLastLoginStatus("CONNECTED");
        account.setLastSyncedAt(java.time.LocalDateTime.now());

        // Sync with User entity for frontend reactivity
        userRepository.findById(userId).ifPresent(user -> {
            updateUserConnectionStatus(user, platform, true, username, account.getEncryptedPassword());
            userRepository.save(user);

            // Trigger initial job search in a background thread to provide immediate "Real
            // Time" results
            new Thread(() -> {
                try {
                    automationService.runJobSearchForUser(user);
                } catch (Exception e) {
                    log.error("Initial real-time job search failed for user {}: {}", user.getEmail(), e.getMessage());
                }
            }).start();
        });

        PlatformAccount saved = accountRepository.save(account);
        log.info("Successfully connected and validated {} account for user {}", platform, userId);
        return ResponseEntity.ok(saved);
    }

    @DeleteMapping("/{platformName}")
    @Operation(summary = "Disconnect a platform account")
    public ResponseEntity<Void> disconnect(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String platformName) {

        String userId = getUserId(userDetails);
        accountRepository.findByUserIdAndPlatformName(userId,
                PlatformAccount.PlatformName.valueOf(platformName.toUpperCase()))
                .ifPresent(accountRepository::delete);

        // Sync with User entity
        userRepository.findById(userId).ifPresent(user -> {
            updateUserConnectionStatus(user, platformName, false, null, null);
            userRepository.save(user);
        });

        return ResponseEntity.noContent().build();
    }

    private void updateUserConnectionStatus(User user, String platform, boolean connected, String email,
            String encPwd) {
        switch (platform.toUpperCase()) {
            case "NAUKRI" -> {
                user.setNaukriConnected(connected);
                user.setNaukriEmail(email);
                user.setNaukriPassword(encPwd);
            }
            case "LINKEDIN" -> {
                user.setLinkedinConnected(connected);
                user.setLinkedinEmail(email);
                user.setLinkedinPassword(encPwd);
            }
            case "INDEED" -> {
                user.setIndeedConnected(connected);
                user.setIndeedEmail(email);
                user.setIndeedPassword(encPwd);
            }
        }
    }

    private String getUserId(UserDetails userDetails) {
        return userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"))
                .getId();
    }
}
