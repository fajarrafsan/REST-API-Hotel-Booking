package com.booking_service.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;

import com.common.security.config.CustomAccessDeniedHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

/**
 * A role check that fails inside the security filter chain has to answer 403.
 *
 * <p>Spring's default handler calls {@code sendError}, which re-dispatches to
 * {@code /error} without authentication; the entry point then answered 401 and
 * the front end, reading 401 as an expired session, signed the user out. The
 * body must therefore be written on the original response.
 */
class AccessDeniedResponseTest {

    // Boot's auto-configured mapper knows java.time; mirror that here so the
    // timestamp on the error body serializes the same way it does at runtime.
    private final CustomAccessDeniedHandler handler =
            new CustomAccessDeniedHandler(new ObjectMapper().registerModule(new JavaTimeModule()));

    @Test
    void writesForbiddenBodyWithoutErrorDispatch() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/admin/bookings");
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.handle(request, response, new AccessDeniedException("Access Denied"));

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentType()).startsWith("application/json");
        // sendError would have set an error message and triggered the /error dispatch.
        assertThat(response.getErrorMessage()).isNull();
        assertThat(response.getContentAsString())
                .contains("\"status\":403")
                .contains("Access denied")
                .contains("/api/admin/bookings");
    }
}
