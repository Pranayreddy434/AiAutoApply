package com.autoapply.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResumeParseResult {
    private String rawText;
    private String skills;
    private String experience;
    private String jobTitles;
    private String technologies;
    private Integer yearsOfExperience;
    private String summary;
    private String education;
    private String certifications;
}
