package com.roomly.notification.service;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

import com.common.messaging.EventType;
import com.roomly.notification.model.NotificationChannel;
import com.roomly.notification.model.NotificationTemplate;
import com.roomly.notification.repository.NotificationTemplateRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class TemplateRenderer {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{\\s*([a-zA-Z0-9_.]+)\\s*}}");
    private static final String MISSING_VALUE = "-";

    private final NotificationTemplateRepository templateRepository;

    public RenderedMessage render(EventType eventType, NotificationChannel channel, Map<String, Object> data) {
        NotificationTemplate template = templateRepository
                .findByEventTypeAndChannelAndIsActiveTrue(eventType, channel)
                .orElse(null);

        if (template == null) {
            // Avoid accidental customer emails for untemplated events (e.g. audit-only).
            log.warn("[TemplateRenderer] No active {} template for {}, skipping notification", channel, eventType);
            return null;
        }

        return new RenderedMessage(
                substitute(template.getTitleTemplate(), data),
                substitute(template.getMessageTemplate(), data));
    }

    public String substitute(String template, Map<String, Object> data) {
        if (template == null || template.isBlank()) {
            return "";
        }
        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            Object value = data == null ? null : data.get(matcher.group(1));
            String replacement = value == null ? MISSING_VALUE : String.valueOf(value);
            matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    public record RenderedMessage(String title, String message) {
    }
}
