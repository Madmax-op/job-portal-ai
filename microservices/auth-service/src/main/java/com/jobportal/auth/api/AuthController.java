package com.jobportal.auth.api;

import com.jobportal.auth.api.dto.IntrospectRequest;
import com.jobportal.auth.api.dto.IntrospectResponse;
import com.jobportal.auth.api.dto.LoginRequest;
import com.jobportal.auth.api.dto.RegisterRequest;
import com.jobportal.auth.api.dto.TokenResponse;
import com.jobportal.auth.domain.AuthUser;
import com.jobportal.auth.notify.RegistrationEmailService;
import com.jobportal.auth.repo.AuthUserRepository;
import com.jobportal.auth.security.JwtService;
import com.jobportal.auth.service.AuthService;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private final AuthService authService;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;
    private final AuthUserRepository authUsers;
    private final RegistrationEmailService registrationEmailService;

    public AuthController(
            AuthService authService,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            UserDetailsService userDetailsService,
            AuthUserRepository authUsers,
            RegistrationEmailService registrationEmailService
    ) {
        this.authService = authService;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.authUsers = authUsers;
        this.registrationEmailService = registrationEmailService;
    }

    /**
     * Used by resume-service candidate matching to resolve emails. Caller must be ADMIN or RECRUITER.
     */
    @PostMapping("/resolve-emails")
    @PreAuthorize("hasAnyAuthority('ADMIN','RECRUITER','ROLE_ADMIN','ROLE_RECRUITER')")
    public Map<String, String> resolveEmails(@RequestBody List<String> usernames) {
        Map<String, String> out = new LinkedHashMap<>();
        if (usernames == null) {
            return out;
        }
        for (String raw : usernames) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            String u = raw.trim();
            authUsers.findByUsername(u).ifPresent(user -> out.put(u, user.getEmail() != null ? user.getEmail() : ""));
        }
        return out;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public TokenResponse register(@RequestBody RegisterRequest req) {
        AuthUser user = authService.register(req);
        registrationEmailService.sendThanksForRegistering(user);
        String token = jwtService.generateToken(user.getUsername(), user.getRole().name());
        return new TokenResponse(token, user.getUsername(), user.getRole().name());
    }

    @PostMapping("/login")
    public TokenResponse login(@RequestBody LoginRequest req) {
        try {
            Authentication auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(req.getUsername(), req.getPassword())
            );
            String username = auth.getName();
            String role = auth.getAuthorities().stream().findFirst().map(a -> a.getAuthority()).orElse("USER");
            String token = jwtService.generateToken(username, role);
            return new TokenResponse(token, username, role);
        } catch (AuthenticationException ex) {
            throw new UnauthorizedException("Invalid credentials");
        }
    }

    @PostMapping("/introspect")
    public IntrospectResponse introspect(@RequestBody IntrospectRequest req) {
        if (req == null || req.getToken() == null || req.getToken().isBlank()) {
            return new IntrospectResponse(false, null, null);
        }

        try {
            String token = req.getToken().trim();
            String username = jwtService.extractUserName(token);
            UserDetails userDetails = userDetailsService.loadUserByUsername(username);
            boolean active = jwtService.validateToken(token, userDetails);
            String role = active ? jwtService.extractRole(token) : null;
            return new IntrospectResponse(active, active ? username : null, role);
        } catch (Exception e) {
            return new IntrospectResponse(false, null, null);
        }
    }
}

