package com.autoapply.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NaukriSearchService {

    private final AdzunaSearchService adzunaSearchService;

    public int searchAndSaveNaukriJobs(String userId, String skills, String location, String jobTitles, Integer yearsOfExp) {
        return adzunaSearchService.searchAndSaveJobs(userId, skills, location, jobTitles, yearsOfExp);
    }
}
