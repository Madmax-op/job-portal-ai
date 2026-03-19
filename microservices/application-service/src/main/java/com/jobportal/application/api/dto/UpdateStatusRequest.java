package com.jobportal.application.api.dto;

import com.jobportal.application.domain.ApplicationStatus;

public class UpdateStatusRequest {
    private ApplicationStatus status;

    public ApplicationStatus getStatus() {
        return status;
    }

    public void setStatus(ApplicationStatus status) {
        this.status = status;
    }
}

