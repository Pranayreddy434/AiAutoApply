package com.autoapply.service;

import com.autoapply.dto.*;
import com.autoapply.exception.*;
import com.autoapply.model.*;
import com.autoapply.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final ApplicationRepository applicationRepository;
    private final JobRepository jobRepository;
    private final ResumeParserService resumeParserService;
    private final AiService aiService;

    @Value("${storage.local.path:./uploads/resumes}")
    private String uploadPath;

    public UserDto getUserById(String id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        return UserDto.fromUser(user);
    }

    public UserDto getUserByEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
        return UserDto.fromUser(user);
    }

    public UserDto updateProfile(String userId, UserDto updateRequest) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (updateRequest.getName() != null)
            user.setName(updateRequest.getName());
        if (updateRequest.getPhoneNumber() != null)
            user.setPhoneNumber(updateRequest.getPhoneNumber());
        if (updateRequest.getLocation() != null)
            user.setLocation(updateRequest.getLocation());
        if (updateRequest.getLinkedinUrl() != null)
            user.setLinkedinUrl(updateRequest.getLinkedinUrl());
        if (updateRequest.getGithubUrl() != null)
            user.setGithubUrl(updateRequest.getGithubUrl());
        if (updateRequest.getPortfolioUrl() != null)
            user.setPortfolioUrl(updateRequest.getPortfolioUrl());
        if (updateRequest.getAutoApplyEnabled() != null)
            user.setAutoApplyEnabled(updateRequest.getAutoApplyEnabled());
        if (updateRequest.getDailyApplyLimit() != null)
            user.setDailyApplyLimit(updateRequest.getDailyApplyLimit());

        return UserDto.fromUser(userRepository.save(user));
    }

    // ── Naukri Account Management ─────────────────────────────────────────────

    /**
     * Save Naukri login credentials for a user.
     * Password is Base64-encoded for basic obfuscation
     * (use AES encryption in production).
     */
    public UserDto connectNaukri(String userId, String naukriEmail, String naukriPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setNaukriEmail(naukriEmail);
        user.setNaukriPassword(Base64.getEncoder().encodeToString(naukriPassword.getBytes()));
        user.setNaukriConnected(true);
        log.info("Naukri account connected for user: {}", userId);
        return UserDto.fromUser(userRepository.save(user));
    }

    /** Remove Naukri credentials for a user. */
    public UserDto disconnectNaukri(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setNaukriEmail(null);
        user.setNaukriPassword(null);
        user.setNaukriConnected(false);
        return UserDto.fromUser(userRepository.save(user));
    }

    /**
     * Returns [email, plainPassword] for use by NaukriApplyService.
     * Never expose this through an API endpoint.
     */
    public String[] getNaukriCredentials(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getNaukriEmail() == null || user.getNaukriPassword() == null) {
            return null;
        }
        String decoded = new String(Base64.getDecoder().decode(user.getNaukriPassword()));
        return new String[] { user.getNaukriEmail(), decoded };
    }

    // ── LinkedIn Account Management ───────────────────────────────────────────

    public UserDto connectLinkedin(String userId, String email, String password) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setLinkedinEmail(email);
        user.setLinkedinPassword(Base64.getEncoder().encodeToString(password.getBytes()));
        user.setLinkedinConnected(true);
        log.info("LinkedIn account connected for user: {}", userId);
        return UserDto.fromUser(userRepository.save(user));
    }

    public UserDto disconnectLinkedin(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setLinkedinEmail(null);
        user.setLinkedinPassword(null);
        user.setLinkedinConnected(false);
        return UserDto.fromUser(userRepository.save(user));
    }

    public String[] getLinkedinCredentials(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getLinkedinEmail() == null || user.getLinkedinPassword() == null) {
            return null;
        }
        String decoded = new String(Base64.getDecoder().decode(user.getLinkedinPassword()));
        return new String[] { user.getLinkedinEmail(), decoded };
    }

    // ── Indeed Account Management ─────────────────────────────────────────────

    public UserDto connectIndeed(String userId, String email, String password) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setIndeedEmail(email);
        user.setIndeedPassword(Base64.getEncoder().encodeToString(password.getBytes()));
        user.setIndeedConnected(true);
        log.info("Indeed account connected for user: {}", userId);
        return UserDto.fromUser(userRepository.save(user));
    }

    public UserDto disconnectIndeed(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setIndeedEmail(null);
        user.setIndeedPassword(null);
        user.setIndeedConnected(false);
        return UserDto.fromUser(userRepository.save(user));
    }

    public String[] getIndeedCredentials(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getIndeedEmail() == null || user.getIndeedPassword() == null) {
            return null;
        }
        String decoded = new String(Base64.getDecoder().decode(user.getIndeedPassword()));
        return new String[] { user.getIndeedEmail(), decoded };
    }

    // ─────────────────────────────────────────────────────────────────────────

    public UserDto uploadResume(String userId, MultipartFile file) throws IOException {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        String contentType = file.getContentType();
        if (contentType == null ||
                (!contentType.equals("application/pdf") &&
                        !contentType.contains("word") &&
                        !contentType.equals("application/octet-stream"))) {
            throw new BadRequestException("Only PDF and DOCX files are supported");
        }

        String fileName = userId + "_" + System.currentTimeMillis() + "_" + file.getOriginalFilename();
        Path uploadDir = Paths.get(uploadPath).toAbsolutePath().normalize();
        Files.createDirectories(uploadDir);
        Path filePath = uploadDir.resolve(fileName);
        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

        ResumeParseResult parseResult = resumeParserService.parseResume(file);

        user.setResumeUrl("/api/resumes/" + fileName);
        user.setResumeText(parseResult.getRawText());
        user.setSkills(parseResult.getSkills());
        user.setExperience(parseResult.getExperience());
        user.setJobTitles(parseResult.getJobTitles());
        user.setTechnologies(parseResult.getTechnologies());
        if (parseResult.getYearsOfExperience() != null) {
            user.setYearsOfExperience(parseResult.getYearsOfExperience());
        }

        log.info("Resume uploaded and parsed for user: {}", userId);
        return UserDto.fromUser(userRepository.save(user));
    }

    public DashboardStatsDto getDashboardStats(String userId) {
        long total = applicationRepository.countByUserId(userId);
        long pending = applicationRepository.countByUserIdAndStatus(userId, Application.ApplicationStatus.PENDING);
        long applied = applicationRepository.countByUserIdAndStatus(userId, Application.ApplicationStatus.APPLIED);
        long interview = applicationRepository.countByUserIdAndStatus(userId, Application.ApplicationStatus.INTERVIEW);
        long rejected = applicationRepository.countByUserIdAndStatus(userId, Application.ApplicationStatus.REJECTED);
        long offers = applicationRepository.countByUserIdAndStatus(userId, Application.ApplicationStatus.OFFER);
        Double avgScore = applicationRepository.avgMatchScoreByUserId(userId);
        long totalJobs = jobRepository.countByIsActiveTrue();

        List<ApplicationDto> recent = applicationRepository
                .findRecentByUserId(userId, PageRequest.of(0, 5))
                .stream().map(ApplicationDto::fromApplication)
                .collect(Collectors.toList());

        return DashboardStatsDto.builder()
                .totalApplications(total)
                .pendingApplications(pending)
                .appliedApplications(applied)
                .interviewApplications(interview)
                .rejectedApplications(rejected)
                .offersReceived(offers)
                .averageMatchScore(avgScore != null ? Math.round(avgScore * 10.0) / 10.0 : 0.0)
                .totalJobsAvailable(totalJobs)
                .recentApplications(recent)
                .build();
    }
}
