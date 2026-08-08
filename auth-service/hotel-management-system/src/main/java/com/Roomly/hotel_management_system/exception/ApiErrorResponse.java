package com.Roomly.hotel_management_system.exception;

import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class ApiErrorResponse {
    private LocalDateTime timestamp;

    private int status;

    private String error;

    private String message;

    private Object errors;

    private String path;
}
