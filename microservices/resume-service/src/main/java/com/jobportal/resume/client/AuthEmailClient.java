package com.jobportal.resume.client;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class AuthEmailClient {

    private final RestClient restClient;

    public AuthEmailClient(@Value("${auth.service.base-url}") String baseUrl) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
    }

    /**
     * Resolves candidate emails for matching UI (requires same JWT as the matching request).
     */
    public Map<String, String> resolveEmails(List<String> usernames, String authorizationHeader) {
        if (authorizationHeader == null
                || !authorizationHeader.startsWith("Bearer ")
                || usernames == null
                || usernames.isEmpty()) {
            return Collections.emptyMap();
        }
        try {
            return restClient
                    .post()
                    .uri("/auth/resolve-emails")
                    .header(HttpHeaders.AUTHORIZATION, authorizationHeader)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(usernames)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, String>>() {});
        } catch (Exception e) {
            return Collections.emptyMap();
        }
    }
}
