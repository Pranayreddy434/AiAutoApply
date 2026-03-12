package com.autoapply.repository;

import com.autoapply.model.AutoApplyAnswer;
import com.autoapply.model.PlatformAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AutoApplyAnswerRepository extends JpaRepository<AutoApplyAnswer, String> {
    List<AutoApplyAnswer> findByUserIdAndPlatform(String userId, PlatformAccount.PlatformName platform);

    List<AutoApplyAnswer> findByUserId(String userId);

    Optional<AutoApplyAnswer> findByUserIdAndIntentKey(String userId, String intentKey);

    Optional<AutoApplyAnswer> findByUserIdAndPlatformAndQuestionKey(
            String userId, PlatformAccount.PlatformName platform, String questionKey);
}
