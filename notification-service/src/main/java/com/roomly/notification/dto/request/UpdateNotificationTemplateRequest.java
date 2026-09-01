package com.roomly.notification.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.validation.constraints.AssertTrue;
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

    @JsonIgnore
    @AssertTrue(message = "titleTemplate must not be blank when provided")
    public boolean isTitleTemplateValid() {
        return titleTemplate == null || !titleTemplate.isBlank();
    }

    @JsonIgnore
    @AssertTrue(message = "messageTemplate must not be blank when provided")
    public boolean isMessageTemplateValid() {
        return messageTemplate == null || !messageTemplate.isBlank();
    }
}
