package com.autoapply.repository;

import com.autoapply.model.PlatformAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PlatformAccountRepository extends JpaRepository<PlatformAccount, String> {
    List<PlatformAccount> findByUserId(String userId);

    Optional<PlatformAccount> findByUserIdAndPlatformName(String userId, PlatformAccount.PlatformName platformName);

    boolean existsByUserIdAndPlatformName(String userId, PlatformAccount.PlatformName platformName);
}
