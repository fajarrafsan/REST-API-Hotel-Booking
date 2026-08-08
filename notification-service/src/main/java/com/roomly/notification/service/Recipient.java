package com.roomly.notification.service;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class Recipient {

    private final Long userId;

    private final String email;

    private final String name;

    public boolean hasEmail() {
        return email != null && !email.isBlank();
    }
}
