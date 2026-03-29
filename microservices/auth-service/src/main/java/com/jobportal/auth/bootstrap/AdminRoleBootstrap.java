package com.jobportal.auth.bootstrap;

import com.jobportal.auth.domain.AuthUser;
import com.jobportal.auth.domain.Role;
import com.jobportal.auth.repo.AuthUserRepository;
import java.util.Arrays;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * On startup, promotes configured emails to {@link Role#ADMIN} (idempotent).
 * The account must already exist (registered once). Comma-separated list in {@code jobportal.admin-emails}.
 */
@Component
public class AdminRoleBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminRoleBootstrap.class);

    private final AuthUserRepository users;

    @Value("${jobportal.admin-emails:}")
    private String adminEmails;

    public AdminRoleBootstrap(AuthUserRepository users) {
        this.users = users;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (adminEmails == null || adminEmails.isBlank()) {
            return;
        }
        Arrays.stream(adminEmails.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .forEach(this::ensureAdmin);
    }

    private void ensureAdmin(String email) {
        users.findByEmailIgnoreCase(email).ifPresentOrElse(this::promoteIfNeeded, () -> log.warn(
                "Configured admin email not found in database (register this user first): {}", email));
    }

    private void promoteIfNeeded(AuthUser user) {
        if (user.getRole() == Role.ADMIN) {
            return;
        }
        user.setRole(Role.ADMIN);
        users.save(user);
        log.info("Role set to ADMIN for {}", user.getEmail());
    }
}
