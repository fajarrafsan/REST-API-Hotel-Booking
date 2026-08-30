package com.hotel_service.exception;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.common.exception.ApiErrorResponse;

import jakarta.servlet.http.HttpServletRequest;

@RestControllerAdvice
public class GlobalExceptionHandler {

        @ExceptionHandler(ResourceNotFoundException.class)
        public ResponseEntity<ApiErrorResponse> handleNotFound(
                        ResourceNotFoundException ex,
                        HttpServletRequest request) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                                .body(buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage(), null, request));
        }

        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<ApiErrorResponse> handleValidation(
                        MethodArgumentNotValidException ex,
                        HttpServletRequest request) {
                Map<String, String> errors = new HashMap<>();
                ex.getBindingResult().getFieldErrors()
                                .forEach(error -> errors.put(error.getField(), error.getDefaultMessage()));

                return ResponseEntity.badRequest()
                                .body(buildErrorResponse(HttpStatus.BAD_REQUEST, "Validation failed", errors, request));
        }

        @ExceptionHandler(AccessDeniedException.class)
        public ResponseEntity<ApiErrorResponse> handleAccessDenied(
                        AccessDeniedException ex,
                        HttpServletRequest request) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                                .body(buildErrorResponse(
                                                HttpStatus.FORBIDDEN,
                                                "Access denied. You don't have permission to access this resource.",
                                                null,
                                                request));
        }

        @ExceptionHandler(BadCredentialsException.class)
        public ResponseEntity<ApiErrorResponse> handleBadCredentials(
                        BadCredentialsException ex,
                        HttpServletRequest request) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                                .body(buildErrorResponse(
                                                HttpStatus.UNAUTHORIZED,
                                                "Invalid username or password.",
                                                null,
                                                request));
        }

        @ExceptionHandler(AuthenticationException.class)
        public ResponseEntity<ApiErrorResponse> handleAuthentication(
                        AuthenticationException ex,
                        HttpServletRequest request) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                                .body(buildErrorResponse(
                                                HttpStatus.UNAUTHORIZED,
                                                "Authentication failed: " + ex.getMessage(),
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
        public ResponseEntity<ApiErrorResponse> handleGeneral(
                        Exception ex,
                        HttpServletRequest request) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                .body(buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage(), null,
                                                request));
        }

        @ExceptionHandler(HttpMessageNotReadableException.class)
        public ResponseEntity<ApiErrorResponse> handleMissingBody(
                        HttpMessageNotReadableException ex, HttpServletRequest request) {
                return ResponseEntity.badRequest()
                                .body(buildErrorResponse(HttpStatus.BAD_REQUEST, "Request body is missing or invalid",
                                                null, request));
        }

        @ExceptionHandler(InvalidFileException.class)
        public ResponseEntity<ApiErrorResponse> handleInvalidFile(
                        InvalidFileException ex,
                        HttpServletRequest request) {
                return ResponseEntity.badRequest()
                                .body(buildErrorResponse(
                                                HttpStatus.BAD_REQUEST,
                                                ex.getMessage(),
                                                null,
                                                request));
        }

        @ExceptionHandler(BadRequestException.class)
        public ResponseEntity<ApiErrorResponse> handleBadRequest(
                        BadRequestException ex,
                        HttpServletRequest request) {
                return ResponseEntity.badRequest()
                                .body(buildErrorResponse(
                                                HttpStatus.BAD_REQUEST,
                                                ex.getMessage(),
                                                null,
                                                request));
        }

        @ExceptionHandler(IllegalArgumentException.class)
        public ResponseEntity<ApiErrorResponse> handleIllegalArgument(
                        IllegalArgumentException ex,
                        HttpServletRequest request) {
                return ResponseEntity.badRequest()
                                .body(buildErrorResponse(
                                                HttpStatus.BAD_REQUEST,
                                                ex.getMessage(),
                                                null,
                                                request));
        }

        @ExceptionHandler(ImageStorageException.class)
        public ResponseEntity<ApiErrorResponse> handleImageStorageException(
                        ImageStorageException ex,
                        HttpServletRequest request) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                .body(buildErrorResponse(
                                                HttpStatus.INTERNAL_SERVER_ERROR,
                                                ex.getMessage(),
                                                null,
                                                request));
        }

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
}
