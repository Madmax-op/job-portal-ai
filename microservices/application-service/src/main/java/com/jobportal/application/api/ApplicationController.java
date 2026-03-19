package com.jobportal.application.api;

import com.jobportal.application.api.dto.ApplyRequest;
import com.jobportal.application.api.dto.UpdateStatusRequest;
import com.jobportal.application.domain.ApplicationStatus;
import com.jobportal.application.domain.JobApplication;
import com.jobportal.application.service.JobApplicationService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {
    private final JobApplicationService applications;

    public ApplicationController(JobApplicationService applications) {
        this.applications = applications;
    }

    // Apply to a job (any authenticated user)
    @PostMapping("/apply")
    @ResponseStatus(HttpStatus.CREATED)
    public JobApplication apply(@RequestBody ApplyRequest req, Authentication auth) {
        if (req.getJobId() == null) {
            throw new IllegalArgumentException("jobId is required");
        }
        return applications.apply(req.getJobId(), auth.getName(), req.getCoverLetter());
    }

    // Track applications for the current user
    @GetMapping("/me")
    public List<JobApplication> myApplications(Authentication auth) {
        return applications.myApplications(auth.getName());
    }

    // List all applications for a job (recruiter/admin only)
    @GetMapping("/job/{jobId}")
    @PreAuthorize("hasAnyAuthority('ADMIN','RECRUITER')")
    public List<JobApplication> byJob(@PathVariable Integer jobId) {
        return applications.byJob(jobId);
    }

    // Update status of an application (recruiter/admin only)
    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyAuthority('ADMIN','RECRUITER')")
    public JobApplication updateStatus(@PathVariable Long id, @RequestBody UpdateStatusRequest req) {
        ApplicationStatus status = req.getStatus();
        if (status == null) {
            throw new IllegalArgumentException("status is required");
        }
        return applications.updateStatus(id, status);
    }
}

