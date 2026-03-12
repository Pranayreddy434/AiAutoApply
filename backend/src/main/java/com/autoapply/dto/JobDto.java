package com.autoapply.dto;

import com.autoapply.model.Job;
import lombok.*;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class JobDto {
    private String id;
    private String title;
    private String company;
    private String description;
    private String requiredSkills;
    private String jobUrl;
    private Job.JobSource source;
    private String location;
    private String salaryRange;
    private String experienceRequired;
    private String employmentType;
    private Boolean isRemote;
    private String companyLogoUrl;
    private LocalDateTime postedDate;
    private String postedTimeText;
    private Double matchScore;
    private Integer fakeScore;
    private Boolean isApplied;

    public static JobDto fromJob(Job job) {
        return JobDto.builder()
                .id(job.getId())
                .title(job.getTitle())
                .company(job.getCompany())
                .description(job.getDescription())
                .requiredSkills(job.getRequiredSkills())
                .jobUrl(job.getJobUrl())
                .source(job.getSource())
                .location(job.getLocation())
                .salaryRange(job.getSalaryRange())
                .experienceRequired(job.getExperienceRequired())
                .employmentType(job.getEmploymentType())
                .isRemote(job.getIsRemote())
                .companyLogoUrl(job.getCompanyLogoUrl())
                .postedDate(job.getPostedDate())
                .postedTimeText(job.getPostedTimeText())
                .fakeScore(job.getFakeScore())
                .matchScore(job.getMatchScore())
                .build();
    }
}
