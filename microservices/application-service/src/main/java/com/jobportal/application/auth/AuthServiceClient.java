package com.jobportal.application.auth;

import com.jobportal.application.auth.dto.IntrospectRequest;
import com.jobportal.application.auth.dto.IntrospectResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class AuthServiceClient {
    private final RestClient restClient;

    public AuthServiceClient(@Value("${auth.service.base-url}") String baseUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    public IntrospectResponse introspect(String token) {
        return restClient.post()
                .uri("/auth/introspect")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new IntrospectRequest(token))
                .retrieve()
                .body(IntrospectResponse.class);
    }
}

