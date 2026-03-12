package com.autoapply.automation;

import com.autoapply.model.Job;
import com.autoapply.model.PlatformAccount;

import java.util.List;

public interface RealTimeJobSearchProvider {
    PlatformAccount.PlatformName getPlatformName();

    List<Job> searchJobs(String userId, String keyword, String location, Integer yearsOfExp);
}
