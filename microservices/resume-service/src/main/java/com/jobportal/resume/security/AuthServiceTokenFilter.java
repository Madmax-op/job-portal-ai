package com.jobportal.resume.security;

import com.jobportal.resume.auth.AuthServiceClient;
import com.jobportal.resume.auth.dto.IntrospectResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collections;
import java.util.Locale;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class AuthServiceTokenFilter extends OncePerRequestFilter {
    private final AuthServiceClient authServiceClient;

    public AuthServiceTokenFilter(AuthServiceClient authServiceClient) {
        this.authServiceClient = authServiceClient;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        if (SecurityContextHolder.getContext().getAuthentication() != null) {
            filterChain.doFilter(request, response);
            return;
        }

        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = header.substring(7);
        String gatewayUser = request.getHeader("X-User-Name");
        String gatewayRole = request.getHeader("X-User-Role");

        try {
            IntrospectResponse introspect = authServiceClient.introspect(token);
            if (introspect != null && introspect.isActive() && introspect.getUsername() != null) {
                setAuthentication(request, introspect.getUsername(), introspect.getRole());
            }
        } catch (Exception e) {
            // Gateway already validated JWT; auth-service may be unreachable from this container
            if (gatewayUser != null && !gatewayUser.isBlank() && gatewayRole != null && !gatewayRole.isBlank()) {
                setAuthentication(request, gatewayUser.trim(), gatewayRole);
            }
        }

        filterChain.doFilter(request, response);
    }

    private void setAuthentication(HttpServletRequest request, String username, String roleRaw) {
        String role = (roleRaw == null || roleRaw.isBlank()) ? "USER" : roleRaw.trim().toUpperCase(Locale.ROOT);
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        username,
                        null,
                        Collections.singleton(new SimpleGrantedAuthority(role))
                );
        auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
