package com.Roomly.hotel_management_system.security.ratelimit;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RateLimitResult {
    private boolean consumed;
    private long remainingTokens;
    private long retryAfterSeconds;
}
