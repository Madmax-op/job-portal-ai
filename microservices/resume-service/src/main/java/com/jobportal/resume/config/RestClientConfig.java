package com.jobportal.resume.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
public class RestClientConfig {

    /**
     * Used for explicit URLs (e.g. {@code job.service.base-url} with host and port). Not load-balanced.
     */
    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
