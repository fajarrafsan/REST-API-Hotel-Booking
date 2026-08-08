package com.roomly.notification.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@ConfigurationProperties(prefix = "notification")
public class NotificationProperties {

    private Email email = new Email();

    private Frontend frontend = new Frontend();

    private Retry retry = new Retry();

    @Getter
    @Setter
    public static class Email {
        private boolean enabled = true;
        private String from;
        private String fromName = "Roomly";
    }

    @Getter
    @Setter
    public static class Frontend {
        private String baseUrl = "http://localhost:5173";
    }

    @Getter
    @Setter
    public static class Retry {
        /** Max SMTP send attempts per notification (includes the first try). */
        private int maxAttempts = 3;
        /** Minimum seconds to wait before retrying a failed email. */
        private int delaySeconds = 60;
    }
}
