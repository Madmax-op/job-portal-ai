package com.jobportal.resume.repo;

import com.jobportal.resume.domain.JobResumeMatch;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface JobResumeMatchRepository extends JpaRepository<JobResumeMatch, Long> {

    @Query("SELECT j FROM JobResumeMatch j WHERE j.jobPostId = :jobId ORDER BY j.matchScore DESC")
    List<JobResumeMatch> findByJobIdOrderByMatchScoreDesc(@Param("jobId") Integer jobId);

    @Query("SELECT j FROM JobResumeMatch j WHERE j.jobPostId = :jobId AND j.resume.id = :resumeId")
    Optional<JobResumeMatch> findByJobPostIdAndResumeId(
            @Param("jobId") Integer jobId, @Param("resumeId") Long resumeId);
}
