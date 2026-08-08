package com.roomly.notification.dto.response;

import com.common.messaging.EventType;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class NotificationPreferenceResponse {

    private Long id;
    private Long userId;
    private EventType eventType;
    private Boolean inAppEnabled;
    private Boolean emailEnabled;
}
