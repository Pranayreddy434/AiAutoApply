package com.autoapply.repository;

import com.autoapply.model.Job;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface JobRepository extends JpaRepository<Job, String> {

        Optional<Job> findByJobUrl(String jobUrl);

        boolean existsByJobUrl(String jobUrl);

        List<Job> findByIsActiveTrueOrderByPostedDateDesc();

        Page<Job> findByIsActiveTrueOrderByPostedDateDesc(Pageable pageable);

        Page<Job> findByIsActiveTrueAndSourceOrderByPostedDateDesc(Job.JobSource source, Pageable pageable);

        Page<Job> findByIsActiveTrueAndPostedDateAfterOrderByPostedDateDesc(java.time.LocalDateTime date,
                        Pageable pageable);

        List<Job> findByIsActiveTrueAndPostedDateAfterOrderByPostedDateDesc(LocalDateTime date);

        Page<Job> findByIsActiveTrueAndSourceAndPostedDateAfterOrderByPostedDateDesc(Job.JobSource source,
                        java.time.LocalDateTime date, Pageable pageable);

        @Query("SELECT j FROM Job j WHERE j.isActive = true AND " +
                        "j.source = :source AND " +
                        "(LOWER(j.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
                        "LOWER(j.description) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
                        "LOWER(j.requiredSkills) LIKE LOWER(CONCAT('%', :keyword, '%')))")
        Page<Job> searchJobsBySource(@Param("keyword") String keyword, @Param("source") Job.JobSource source,
                        Pageable pageable);

        @Query("SELECT j FROM Job j WHERE j.isActive = true AND " +
                        "(LOWER(j.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
                        "LOWER(j.description) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
                        "LOWER(j.requiredSkills) LIKE LOWER(CONCAT('%', :keyword, '%')))")
        Page<Job> searchJobs(@Param("keyword") String keyword, Pageable pageable);

        @Query("SELECT j FROM Job j WHERE j.isActive = true AND " +
                        "j.source = :source AND j.postedDate > :date AND " +
                        "(LOWER(j.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
                        "LOWER(j.description) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
                        "LOWER(j.requiredSkills) LIKE LOWER(CONCAT('%', :keyword, '%')))")
        Page<Job> searchJobsBySourceAndDate(@Param("keyword") String keyword, @Param("source") Job.JobSource source,
                        @Param("date") java.time.LocalDateTime date, Pageable pageable);

        @Query("SELECT j FROM Job j WHERE j.isActive = true AND j.postedDate > :date AND " +
                        "(LOWER(j.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
                        "LOWER(j.description) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
                        "LOWER(j.requiredSkills) LIKE LOWER(CONCAT('%', :keyword, '%')))")
        Page<Job> searchJobsAndDate(@Param("keyword") String keyword, @Param("date") java.time.LocalDateTime date,
                        Pageable pageable);

        @Query("SELECT j FROM Job j WHERE j.isActive = true AND j.source = :source ORDER BY j.postedDate DESC")
        List<Job> findBySource(@Param("source") Job.JobSource source);

        @Query("SELECT j FROM Job j WHERE j.isActive = true AND j.location LIKE %:location%")
        List<Job> findByLocation(@Param("location") String location);

        long countByIsActiveTrue();

        @Modifying
        @Query("UPDATE Job j SET j.isActive = false WHERE j.isActive = true AND j.postedDate < :cutoff")
        int deactivateJobsPostedBefore(@Param("cutoff") LocalDateTime cutoff);

        @Query("SELECT j.source, COUNT(j) FROM Job j WHERE j.isActive = true GROUP BY j.source")
        List<Object[]> countJobsBySource();
}
