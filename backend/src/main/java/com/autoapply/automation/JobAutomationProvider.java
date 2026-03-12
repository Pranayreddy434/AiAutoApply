package com.autoapply.automation;

import com.autoapply.model.Job;
import com.autoapply.model.PlatformAccount;

import java.util.List;
import java.util.Map;

public interface JobAutomationProvider {

    /**
     * Attempts to login to the platform using provided account.
     * Returns true if successful.
     */
    boolean login(PlatformAccount account);

    /**
     * Searches for jobs based on keyword and location.
     * Returns a list of jobs metadata extracted.
     */
    List<Job> searchJobs(String keyword, String location, Integer yearsOfExp);

    /**
     * Applies to a specific job.
     */
    Map<String, Object> applyToJob(String jobUrl, String resumePath, String coverLetter);

    PlatformAccount.PlatformName getPlatformName();
}
