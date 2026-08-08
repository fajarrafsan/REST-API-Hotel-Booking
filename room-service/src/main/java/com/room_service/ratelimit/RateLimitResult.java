package com.room_service.ratelimit;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RateLimitResult {
    private boolean consumed;
    private long remainingTokens;
    private long retryAfterSeconds;
}
