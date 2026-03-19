package com.jobportal.user.api;

import com.jobportal.user.api.dto.UpdateProfileRequest;
import com.jobportal.user.domain.UserProfile;
import com.jobportal.user.service.UserProfileService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users")
public class UserController {
    private final UserProfileService userProfileService;

    public UserController(UserProfileService userProfileService) {
        this.userProfileService = userProfileService;
    }

    @GetMapping("/me")
    public UserProfile me(Authentication authentication) {
        return userProfileService.getOrCreateDefault(authentication.getName());
    }

    @PutMapping("/me")
    public UserProfile updateMe(@RequestBody UpdateProfileRequest req, Authentication authentication) {
        UserProfile changes = new UserProfile();
        changes.setFullName(req.getFullName());
        changes.setPhone(req.getPhone());
        changes.setHeadline(req.getHeadline());
        changes.setSummary(req.getSummary());
        return userProfileService.update(authentication.getName(), changes);
    }
}

