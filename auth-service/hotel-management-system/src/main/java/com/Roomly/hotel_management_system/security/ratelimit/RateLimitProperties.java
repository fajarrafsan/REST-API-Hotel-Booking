package com.Roomly.hotel_management_system.security.ratelimit;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.rate-limit")
public class RateLimitProperties {
    private boolean enabled = true;

    private List<String> skipPaths = new ArrayList<>();

    private Limit defaultLimit = new Limit();

    private List<EndpointLimit> endpoints = new ArrayList<>();

    @Getter
    @Setter
    public static class Limit {
        private long capacity = 100;
        private long refillTokens = 100;
        private Duration refillPeriod = Duration.ofMinutes(1);
    }

    @Getter
    @Setter
    public static class EndpointLimit {
        private String path;
        private long capacity = 100;
        private long refillTokens = 100;
        private Duration refillPeriod = Duration.ofMinutes(1);
    }
}
