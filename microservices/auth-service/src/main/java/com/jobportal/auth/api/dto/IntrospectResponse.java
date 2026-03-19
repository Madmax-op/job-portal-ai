package com.jobportal.auth.api.dto;

public class IntrospectResponse {
    private boolean active;
    private String username;
    private String role;

    public IntrospectResponse() {}

    public IntrospectResponse(boolean active, String username, String role) {
        this.active = active;
        this.username = username;
        this.role = role;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }
}

