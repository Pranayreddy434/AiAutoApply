package com.autoapply.dto;

import com.autoapply.model.Application;
import lombok.*;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApplicationDto {
    private String id;
    private String userId;
    private String jobId;
    private String jobTitle;
    private String company;
    private String jobUrl;
    private String companyLogoUrl;
    private Double matchScore;
    private Application.ApplicationStatus status;
    private LocalDateTime appliedDate;
    private String coverLetter;
    private String notes;
    private LocalDateTime interviewDate;
    private Boolean autoApplied;
    private LocalDateTime createdAt;

    public static ApplicationDto fromApplication(Application app) {
        return ApplicationDto.builder()
                .id(app.getId())
                .userId(app.getUserId())
                .jobId(app.getJobId())
                .jobTitle(app.getJobTitle())
                .company(app.getCompany())
                .matchScore(app.getMatchScore())
                .status(app.getStatus())
                .appliedDate(app.getAppliedDate())
                .coverLetter(app.getCoverLetter())
                .notes(app.getNotes())
                .interviewDate(app.getInterviewDate())
                .autoApplied(app.getAutoApplied())
                .createdAt(app.getCreatedAt())
                .build();
    }
}
