package com.Roomly.hotel_management_system.exception;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import jakarta.servlet.http.HttpServletRequest;

@RestControllerAdvice
public class GlobalExceptionHandler {

        private ApiErrorResponse buildErrorResponse(
                        HttpStatus status,
                        String message,
                        Object errors,
                        HttpServletRequest request) {

                return ApiErrorResponse.builder()
                                .timestamp(LocalDateTime.now())
                                .status(status.value())
                                .error(status.getReasonPhrase())
                                .message(message)
                                .errors(errors)
                                .path(request.getRequestURI())
                                .build();
        }

        @ExceptionHandler(ResourceNotFoundException.class)
        public ResponseEntity<ApiErrorResponse> handleResourceNotFound(
                        ResourceNotFoundException ex,
                        HttpServletRequest request) {

                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                                .body(
                                                buildErrorResponse(
                                                                HttpStatus.NOT_FOUND,
                                                                ex.getMessage(),
                                                                null,
                                                                request));
        }

        @ExceptionHandler(EmailAlreadyExistsException.class)
        public ResponseEntity<ApiErrorResponse> handleEmailAlreadyExists(
                        EmailAlreadyExistsException ex,
                        HttpServletRequest request) {

                return ResponseEntity.badRequest()
                                .body(
                                                buildErrorResponse(
                                                                HttpStatus.BAD_REQUEST,
                                                                ex.getMessage(),
                                                                null,
                                                                request));
        }

        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<ApiErrorResponse> handleValidationException(
                        MethodArgumentNotValidException ex,
                        HttpServletRequest request) {

                Map<String, String> validationErrors = new HashMap<>();

                ex.getBindingResult()
                                .getFieldErrors()
                                .forEach(error -> validationErrors.put(
                                                error.getField(),
                                                error.getDefaultMessage()));

                return ResponseEntity.badRequest()
                                .body(
                                                buildErrorResponse(
                                                                HttpStatus.BAD_REQUEST,
                                                                "Validation failed",
                                                                validationErrors,
                                                                request));
        }

        @ExceptionHandler(InvalidCredentialsException.class)
        public ResponseEntity<ApiErrorResponse> handleInvalidCredentials(
                        InvalidCredentialsException ex,
                        HttpServletRequest request) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                                .body(
                                                buildErrorResponse(
                                                                HttpStatus.UNAUTHORIZED,
                                                                ex.getMessage(),
                                                                null,
                                                                request));
        }

        @ExceptionHandler(InvalidTokenException.class)
        public ResponseEntity<ApiErrorResponse> handleInvalidToken(
                        InvalidTokenException ex,
                        HttpServletRequest request) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                                .body(
                                                buildErrorResponse(
                                                                HttpStatus.UNAUTHORIZED,
                                                                ex.getMessage(),
                                                                null,
                                                                request));
        }

        /**
         * A {@code @PreAuthorize} denial arrives here as an
         * {@link AccessDeniedException}. Without this handler it fell through to
         * the generic one and a signed-in user without the right role got a 500;
         * the front end reads that as a broken service instead of a permission
         * problem.
         */
        @ExceptionHandler(AccessDeniedException.class)
        public ResponseEntity<ApiErrorResponse> handleAccessDenied(
                        AccessDeniedException ex,
                        HttpServletRequest request) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                                .body(
                                                buildErrorResponse(
                                                                HttpStatus.FORBIDDEN,
                                                                "Access denied. You don't have permission to access this resource.",
                                                                null,
                                                                request));
        }

        /**
         * A path variable that is not a number (a typo, or a client hitting
         * /api/bookings/my instead of /me) used to surface as a 500 through the
         * generic handler, which reads as a broken service instead of a bad URL.
         */
        @ExceptionHandler(MethodArgumentTypeMismatchException.class)
        public ResponseEntity<ApiErrorResponse> handleTypeMismatch(
                        MethodArgumentTypeMismatchException ex,
                        HttpServletRequest request) {
                return ResponseEntity.badRequest()
                                .body(buildErrorResponse(
                                                HttpStatus.BAD_REQUEST,
                                                "Invalid value for '" + ex.getName() + "' in the request path or query",
                                                null,
                                                request));
        }

        @ExceptionHandler(Exception.class)
        public ResponseEntity<ApiErrorResponse> handleGeneric(
                        Exception ex,
                        HttpServletRequest request) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                .body(
                                                buildErrorResponse(
                                                                HttpStatus.INTERNAL_SERVER_ERROR,
                                                                ex.getMessage(),
                                                                null,
                                                                request));
        }
}
