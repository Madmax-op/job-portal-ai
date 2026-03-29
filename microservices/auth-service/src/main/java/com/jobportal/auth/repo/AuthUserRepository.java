package com.jobportal.auth.repo;

import com.jobportal.auth.domain.AuthUser;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuthUserRepository extends JpaRepository<AuthUser, String> {
    Optional<AuthUser> findByUsername(String username);

    Optional<AuthUser> findByEmailIgnoreCase(String email);

    boolean existsByEmail(String email);
    boolean existsByUsername(String username);
}

