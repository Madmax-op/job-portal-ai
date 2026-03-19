package com.jobportal.application.service;

import com.jobportal.application.domain.ApplicationStatus;
import com.jobportal.application.domain.JobApplication;
import com.jobportal.application.repo.JobApplicationRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JobApplicationService {
    private final JobApplicationRepository applications;

    public JobApplicationService(JobApplicationRepository applications) {
        this.applications = applications;
    }

    @Transactional
    public JobApplication apply(Integer jobId, String username, String coverLetter) {
        JobApplication app = new JobApplication();
        app.setJobId(jobId);
        app.setApplicantUsername(username);
        app.setCoverLetter(coverLetter);
        app.setStatus(ApplicationStatus.APPLIED);
        app.setAppliedAt(Instant.now());
        return applications.save(app);
    }

    @Transactional(readOnly = true)
    public List<JobApplication> myApplications(String username) {
        return applications.findByApplicantUsernameOrderByAppliedAtDesc(username);
    }

    @Transactional(readOnly = true)
    public List<JobApplication> byJob(Integer jobId) {
        return applications.findByJobIdOrderByAppliedAtDesc(jobId);
    }

    @Transactional
    public JobApplication updateStatus(Long id, ApplicationStatus status) {
        JobApplication app = applications.findById(id)
                .orElseThrow(() -> new NotFoundException("Application not found: " + id));
        app.setStatus(status);
        return applications.save(app);
    }
}

