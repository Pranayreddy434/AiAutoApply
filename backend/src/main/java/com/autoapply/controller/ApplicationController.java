package com.autoapply.controller;

import com.autoapply.dto.ApplicationDto;
import com.autoapply.model.Application;
import com.autoapply.repository.UserRepository;
import com.autoapply.service.ApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/applications")
@RequiredArgsConstructor
@Tag(name = "Applications", description = "Job application management APIs")
@SecurityRequirement(name = "Bearer Authentication")
public class ApplicationController {

    private final ApplicationService applicationService;
    private final UserRepository userRepository;

    @GetMapping
    @Operation(summary = "Get all applications for current user")
    public ResponseEntity<Page<ApplicationDto>> getApplications(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String status) {
        String userId = getUserId(userDetails);
        return ResponseEntity.ok(applicationService.getUserApplications(userId, page, size, status));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get application details by ID")
    public ResponseEntity<ApplicationDto> getApplication(
            @PathVariable String id,
            @AuthenticationPrincipal UserDetails userDetails) {
        String userId = getUserId(userDetails);
        return ResponseEntity.ok(applicationService.getApplicationById(id, userId));
    }

    @PostMapping
    @Operation(summary = "Create or get a job application")
    public ResponseEntity<ApplicationDto> createApplication(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam String jobId,
            @RequestParam(defaultValue = "true") boolean generateCoverLetter) {
        String userId = getUserId(userDetails);
        if (userId == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        
        ApplicationDto app = applicationService.createApplication(userId, jobId, generateCoverLetter);
        return ResponseEntity.ok(app);
    }

    @PostMapping("/{id}/auto-apply")
    @Operation(summary = "Trigger auto-apply bot for an application")
    public ResponseEntity<Map<String, String>> autoApply(
            @PathVariable String id,
            @AuthenticationPrincipal UserDetails userDetails) {
        String userId = getUserId(userDetails);
        applicationService.getApplicationById(id, userId);
        applicationService.autoApply(id);
        return ResponseEntity.accepted().body(Map.of(
                "message", "Auto-apply initiated. Check back shortly.",
                "applicationId", id));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Update application status manually")
    public ResponseEntity<ApplicationDto> updateStatus(
            @PathVariable String id,
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody Map<String, String> body) {
        String userId = getUserId(userDetails);
        Application.ApplicationStatus status = Application.ApplicationStatus.valueOf(
                body.get("status").toUpperCase());
        return ResponseEntity.ok(applicationService.updateApplicationStatus(id, userId, status, body.get("notes")));
    }

    @PostMapping("/{id}/cover-letter")
    @Operation(summary = "Generate AI cover letter for a job application")
    public ResponseEntity<Map<String, String>> generateCoverLetter(
            @PathVariable String id,
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam String jobId) {
        String userId = getUserId(userDetails);
        String coverLetter = applicationService.generateCoverLetter(userId, jobId);
        return ResponseEntity.ok(Map.of("coverLetter", coverLetter));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an application")
    public ResponseEntity<Void> deleteApplication(
            @PathVariable String id,
            @AuthenticationPrincipal UserDetails userDetails) {
        String userId = getUserId(userDetails);
        applicationService.deleteApplication(id, userId);
        return ResponseEntity.noContent().build();
    }

    private String getUserId(UserDetails userDetails) {
        if (userDetails == null) return null;
        return userRepository.findByEmail(userDetails.getUsername())
                .map(com.autoapply.model.User::getId).orElse(null);
    }
}
