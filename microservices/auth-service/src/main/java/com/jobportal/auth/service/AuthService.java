package com.jobportal.auth.service;

import com.jobportal.auth.api.dto.RegisterRequest;
import com.jobportal.auth.domain.AuthUser;
import com.jobportal.auth.domain.Role;
import com.jobportal.auth.repo.AuthUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final AuthUserRepository users;
    private final PasswordEncoder passwordEncoder;

    public AuthService(AuthUserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public AuthUser register(RegisterRequest req) {
        String email = req.getEmail() == null ? null : req.getEmail().trim();
        String username = req.getUsername() == null ? null : req.getUsername().trim();
        String password = req.getPassword();

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("email is required");
        }
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("username is required");
        }
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("password is required");
        }

        if (users.existsByEmail(email)) {
            throw new IllegalArgumentException("email already exists");
        }
        if (users.existsByUsername(username)) {
            throw new IllegalArgumentException("username already exists");
        }

        Role role = parseRoleForPublicRegistration(req.getRole());

        AuthUser user = new AuthUser();
        user.setEmail(email);
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(role);

        return users.save(user);
    }

    private Role parseRoleForPublicRegistration(String roleRaw) {
        String role = roleRaw == null ? "USER" : roleRaw.trim().toUpperCase();
        return switch (role) {
            case "USER" -> Role.USER;
            case "RECRUITER" -> Role.RECRUITER;
            default -> throw new IllegalArgumentException("Invalid role. Allowed: USER, RECRUITER");
        };
    }
}

