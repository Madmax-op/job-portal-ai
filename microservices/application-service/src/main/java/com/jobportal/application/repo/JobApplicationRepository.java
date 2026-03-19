package com.jobportal.application.repo;

import com.jobportal.application.domain.JobApplication;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {
    List<JobApplication> findByApplicantUsernameOrderByAppliedAtDesc(String applicantUsername);
    List<JobApplication> findByJobIdOrderByAppliedAtDesc(Integer jobId);
}

