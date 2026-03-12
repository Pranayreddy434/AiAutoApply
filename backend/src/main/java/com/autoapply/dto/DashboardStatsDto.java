package com.autoapply.dto;

import lombok.*;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DashboardStatsDto {
    private Long totalApplications;
    private Long pendingApplications;
    private Long appliedApplications;
    private Long interviewApplications;
    private Long rejectedApplications;
    private Long offersReceived;
    private Double averageMatchScore;
    private Long totalJobsAvailable;
    private Long totalMatchingJobs;
    private List<ApplicationDto> recentApplications;
}
