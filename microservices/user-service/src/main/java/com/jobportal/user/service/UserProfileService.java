package com.jobportal.user.service;

import com.jobportal.user.domain.UserProfile;
import com.jobportal.user.repo.UserProfileRepository;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserProfileService {
    private final UserProfileRepository profiles;

    public UserProfileService(UserProfileRepository profiles) {
        this.profiles = profiles;
    }

    @Transactional(readOnly = true)
    public UserProfile getOrCreateDefault(String username) {
        return profiles.findById(username)
                .orElseGet(() -> {
                    UserProfile p = new UserProfile();
                    p.setUsername(username);
                    p.setCreatedAt(Instant.now());
                    p.setUpdatedAt(Instant.now());
                    return profiles.save(p);
                });
    }

    @Transactional
    public UserProfile update(String username, UserProfile changes) {
        UserProfile existing = getOrCreateDefault(username);

        existing.setFullName(changes.getFullName());
        existing.setPhone(changes.getPhone());
        existing.setHeadline(changes.getHeadline());
        existing.setSummary(changes.getSummary());
        existing.setUpdatedAt(Instant.now());

        return profiles.save(existing);
    }
}

