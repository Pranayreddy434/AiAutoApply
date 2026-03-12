package com.autoapply.repository;

import com.autoapply.model.Application;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ApplicationRepository extends JpaRepository<Application, String> {

    List<Application> findByUserIdOrderByCreatedAtDesc(String userId);

    Page<Application> findByUserIdOrderByCreatedAtDesc(String userId, Pageable pageable);

    Optional<Application> findByUserIdAndJobId(String userId, String jobId);

    @Query("SELECT a FROM Application a WHERE a.userId = :userId AND a.jobId = :jobId ORDER BY a.createdAt DESC")
    List<Application> findByUserIdAndJobIdList(@Param("userId") String userId, @Param("jobId") String jobId);

    boolean existsByUserIdAndJobId(String userId, String jobId);

    List<Application> findByUserIdAndStatus(String userId, Application.ApplicationStatus status);

    long countByUserId(String userId);

    long countByUserIdAndStatus(String userId, Application.ApplicationStatus status);

    @Query("SELECT AVG(a.matchScore) FROM Application a WHERE a.userId = :userId")
    Double avgMatchScoreByUserId(@Param("userId") String userId);

    @Query("SELECT a FROM Application a WHERE a.userId = :userId ORDER BY a.createdAt DESC")
    List<Application> findRecentByUserId(@Param("userId") String userId, Pageable pageable);
}
