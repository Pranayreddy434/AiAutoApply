package com.autoapply.controller;

import com.autoapply.dto.*;
import com.autoapply.model.User;
import com.autoapply.repository.UserRepository;
import com.autoapply.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Users", description = "User profile and resume management")
@SecurityRequirement(name = "Bearer Authentication")
public class UserController {

    private final UserService userService;
    private final UserRepository userRepository;

    @GetMapping("/me")
    @Operation(summary = "Get current user profile")
    public ResponseEntity<UserDto> getCurrentUser(@AuthenticationPrincipal UserDetails userDetails) {
        if (userDetails == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(userService.getUserByEmail(userDetails.getUsername()));
    }

    @PutMapping("/me")
    @Operation(summary = "Update current user profile")
    public ResponseEntity<UserDto> updateProfile(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody UserDto updateRequest) {
        String userId = getUserId(userDetails);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(userService.updateProfile(userId, updateRequest));
    }

    @PostMapping("/me/resume")
    @Operation(summary = "Upload resume (PDF or DOCX)")
    public ResponseEntity<UserDto> uploadResume(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam("file") MultipartFile file) throws Exception {
        String userId = getUserId(userDetails);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(userService.uploadResume(userId, file));
    }

    @GetMapping("/me/dashboard")
    @Operation(summary = "Get dashboard statistics")
    public ResponseEntity<DashboardStatsDto> getDashboard(@AuthenticationPrincipal UserDetails userDetails) {
        String userId = getUserId(userDetails);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(userService.getDashboardStats(userId));
    }

    // ── Naukri Account ────────────────────────────────────────────────────────

    @PostMapping("/me/naukri/connect")
    @Operation(summary = "Save Naukri account credentials for auto-apply")
    public ResponseEntity<UserDto> connectNaukri(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody Map<String, String> body) {
        try {
            String userId = getUserId(userDetails);
            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }
            String naukriEmail = body.get("naukriEmail");
            String naukriPassword = body.get("naukriPassword");
            if (naukriEmail == null || naukriPassword == null || naukriEmail.isBlank() || naukriPassword.isBlank()) {
                return ResponseEntity.badRequest().body(null);
            }
            UserDto updated = userService.connectNaukri(userId, naukriEmail, naukriPassword);
            log.info("Naukri credentials saved for user: {}", userDetails.getUsername());
            return ResponseEntity.ok(updated);
        } catch (Exception e) {
            log.error("Failed to save Naukri credentials: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    @DeleteMapping("/me/naukri/disconnect")
    @Operation(summary = "Remove saved Naukri credentials")
    public ResponseEntity<UserDto> disconnectNaukri(@AuthenticationPrincipal UserDetails userDetails) {
        String userId = getUserId(userDetails);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(userService.disconnectNaukri(userId));
    }

    /**
     * Returns decoded Naukri credentials so the frontend can pre-fill a launch
     * page.
     * Only accessible by the authenticated user themselves — never exposed
     * publicly.
     */
    @GetMapping("/me/naukri/credentials")
    @Operation(summary = "Get stored Naukri credentials for quick-launch (email + password)")
    public ResponseEntity<Map<String, String>> getNaukriCredentials(
            @AuthenticationPrincipal UserDetails userDetails) {
        String userId = getUserId(userDetails);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }
        String[] creds = userService.getNaukriCredentials(userId);
        if (creds == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Naukri account not connected"));
        }
        return ResponseEntity.ok(Map.of(
                "email", creds[0],
                "password", creds[1]));
    }

    // ── LinkedIn Account ──────────────────────────────────────────────────────

    @PostMapping("/me/linkedin/connect")
    @Operation(summary = "Save LinkedIn account credentials")
    public ResponseEntity<UserDto> connectLinkedin(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody Map<String, String> body) {
        try {
            String userId = getUserId(userDetails);
            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }
            String email = body.get("email");
            String password = body.get("password");
            if (email == null || password == null || email.isBlank() || password.isBlank()) {
                return ResponseEntity.badRequest().body(null);
            }
            UserDto updated = userService.connectLinkedin(userId, email, password);
            return ResponseEntity.ok(updated);
        } catch (Exception e) {
            log.error("Failed to save LinkedIn credentials: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    @DeleteMapping("/me/linkedin/disconnect")
    @Operation(summary = "Remove saved LinkedIn credentials")
    public ResponseEntity<UserDto> disconnectLinkedin(@AuthenticationPrincipal UserDetails userDetails) {
        String userId = getUserId(userDetails);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(userService.disconnectLinkedin(userId));
    }

    @GetMapping("/me/linkedin/credentials")
    public ResponseEntity<Map<String, String>> getLinkedinCredentials(
            @AuthenticationPrincipal UserDetails userDetails) {
        String userId = getUserId(userDetails);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }
        String[] creds = userService.getLinkedinCredentials(userId);
        if (creds == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "LinkedIn account not connected"));
        }
        return ResponseEntity.ok(Map.of("email", creds[0], "password", creds[1]));
    }

    // ── Indeed Account ────────────────────────────────────────────────────────

    @PostMapping("/me/indeed/connect")
    @Operation(summary = "Save Indeed account credentials")
    public ResponseEntity<UserDto> connectIndeed(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody Map<String, String> body) {
        try {
            String userId = getUserId(userDetails);
            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }
            String email = body.get("email");
            String password = body.get("password");
            if (email == null || password == null || email.isBlank() || password.isBlank()) {
                return ResponseEntity.badRequest().body(null);
            }
            UserDto updated = userService.connectIndeed(userId, email, password);
            return ResponseEntity.ok(updated);
        } catch (Exception e) {
            log.error("Failed to save Indeed credentials: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    @DeleteMapping("/me/indeed/disconnect")
    @Operation(summary = "Remove saved Indeed credentials")
    public ResponseEntity<UserDto> disconnectIndeed(@AuthenticationPrincipal UserDetails userDetails) {
        String userId = getUserId(userDetails);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(userService.disconnectIndeed(userId));
    }

    @GetMapping("/me/indeed/credentials")
    public ResponseEntity<Map<String, String>> getIndeedCredentials(@AuthenticationPrincipal UserDetails userDetails) {
        String userId = getUserId(userDetails);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }
        String[] creds = userService.getIndeedCredentials(userId);
        if (creds == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Indeed account not connected"));
        }
        return ResponseEntity.ok(Map.of("email", creds[0], "password", creds[1]));
    }

    // ─────────────────────────────────────────────────────────────────────────

    private String getUserId(UserDetails userDetails) {
        if (userDetails == null) {
            return null;
        }
        return userRepository.findByEmail(userDetails.getUsername())
                .map(User::getId)
                .orElse(null);
    }
}
