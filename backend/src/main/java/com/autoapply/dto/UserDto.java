package com.autoapply.dto;

import com.autoapply.model.User;
import lombok.*;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserDto {
    private String id;
    private String name;
    private String email;
    private String resumeUrl;
    private String skills;
    private String experience;
    private String jobTitles;
    private String technologies;
    private Integer yearsOfExperience;
    private String phoneNumber;
    private String location;
    private String linkedinUrl;
    private String githubUrl;
    private String portfolioUrl;
    private User.Role role;
    private Boolean autoApplyEnabled;
    private Integer dailyApplyLimit;
    private LocalDateTime createdAt;

    // Platform connection status fields (passwords are NEVER returned)
    private String naukriEmail;
    private Boolean naukriConnected;
    private String linkedinEmail;
    private Boolean linkedinConnected;
    private String indeedEmail;
    private Boolean indeedConnected;

    public static UserDto fromUser(User user) {
        return UserDto.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .resumeUrl(user.getResumeUrl())
                .skills(user.getSkills())
                .experience(user.getExperience())
                .jobTitles(user.getJobTitles())
                .technologies(user.getTechnologies())
                .yearsOfExperience(user.getYearsOfExperience())
                .phoneNumber(user.getPhoneNumber())
                .location(user.getLocation())
                .linkedinUrl(user.getLinkedinUrl())
                .githubUrl(user.getGithubUrl())
                .portfolioUrl(user.getPortfolioUrl())
                .role(user.getRole())
                .autoApplyEnabled(user.getAutoApplyEnabled())
                .dailyApplyLimit(user.getDailyApplyLimit())
                .createdAt(user.getCreatedAt())
                .naukriEmail(user.getNaukriEmail())
                .naukriConnected(Boolean.TRUE.equals(user.getNaukriConnected()))
                .linkedinEmail(user.getLinkedinEmail())
                .linkedinConnected(Boolean.TRUE.equals(user.getLinkedinConnected()))
                .indeedEmail(user.getIndeedEmail())
                .indeedConnected(Boolean.TRUE.equals(user.getIndeedConnected()))
                .build();
    }
}
