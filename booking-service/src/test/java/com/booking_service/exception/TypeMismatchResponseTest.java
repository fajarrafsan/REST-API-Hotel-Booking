package com.booking_service.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import com.common.exception.ApiErrorResponse;

/**
 * A non-numeric path variable is a bad request, not a server fault.
 *
 * <p>{@code GET /api/bookings/my} (a client typo for {@code /me}) bound "my" to
 * a {@code Long} path variable and fell through to the generic handler as a
 * 500, which reads as a broken service.
 */
class TypeMismatchResponseTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void answersBadRequestAndNamesTheOffendingParameter() {
        MethodArgumentTypeMismatchException ex = new MethodArgumentTypeMismatchException(
                "my", Long.class, "bookingId", null, new NumberFormatException("For input string: \"my\""));

        ResponseEntity<ApiErrorResponse> response =
                handler.handleTypeMismatch(ex, new MockHttpServletRequest("GET", "/api/bookings/my"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(400);
        assertThat(response.getBody().getMessage()).contains("bookingId");
        assertThat(response.getBody().getPath()).isEqualTo("/api/bookings/my");
    }
}
