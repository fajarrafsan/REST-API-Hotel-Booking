package com.roomly.notification.dto.request;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import com.common.messaging.EventType;
import com.roomly.notification.controller.internal.InternalNotificationController.InternalSendRequest;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class NotificationRequestValidationTest {

    private static final ValidatorFactory VALIDATOR_FACTORY = Validation.buildDefaultValidatorFactory();
    private static final Validator VALIDATOR = VALIDATOR_FACTORY.getValidator();

    @AfterAll
    static void closeValidatorFactory() {
        VALIDATOR_FACTORY.close();
    }

    @Test
    void manualOverrideRequiresBothFieldsOrNeither() {
        SendNotificationRequest request = validManualRequest();
        assertThat(VALIDATOR.validate(request)).isEmpty();

        request.setTitle("Custom title");
        assertThat(VALIDATOR.validate(request))
                .extracting(violation -> violation.getMessage())
                .contains("title and message must both be provided, or both be omitted");

        request.setMessage("Custom message");
        assertThat(VALIDATOR.validate(request)).isEmpty();

        request.setTitle("   ");
        assertThat(VALIDATOR.validate(request)).isNotEmpty();
    }

    @Test
    void internalManualOverrideUsesTheSamePairRule() {
        InternalSendRequest request = new InternalSendRequest();
        request.setUserId(1L);
        request.setEventType(EventType.BOOKING_CONFIRMED);
        request.setMessage("Message without title");

        assertThat(VALIDATOR.validate(request))
                .extracting(violation -> violation.getMessage())
                .contains("title and message must both be provided, or both be omitted");
    }

    @Test
    void templatePatchRejectsBlankFieldsButAllowsOmittedFields() {
        UpdateNotificationTemplateRequest request = new UpdateNotificationTemplateRequest();
        request.setIsActive(false);
        assertThat(VALIDATOR.validate(request)).isEmpty();

        request.setTitleTemplate(" \t ");
        assertThat(VALIDATOR.validate(request))
                .extracting(violation -> violation.getMessage())
                .contains("titleTemplate must not be blank when provided");

        request.setTitleTemplate("Updated title");
        request.setMessageTemplate("\n");
        assertThat(VALIDATOR.validate(request))
                .extracting(violation -> violation.getMessage())
                .contains("messageTemplate must not be blank when provided");
    }

    private SendNotificationRequest validManualRequest() {
        SendNotificationRequest request = new SendNotificationRequest();
        request.setUserIds(List.of(1L));
        request.setEventType(EventType.BOOKING_CONFIRMED);
        return request;
    }
}
