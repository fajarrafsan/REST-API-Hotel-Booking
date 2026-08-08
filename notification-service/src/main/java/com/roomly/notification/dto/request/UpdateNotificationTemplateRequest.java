package com.roomly.notification.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateNotificationTemplateRequest {

    @Size(max = 200, message = "titleTemplate must not exceed 200 characters")
    private String titleTemplate;

    @Size(max = 4000, message = "messageTemplate must not exceed 4000 characters")
    private String messageTemplate;

    private Boolean isActive;
}
