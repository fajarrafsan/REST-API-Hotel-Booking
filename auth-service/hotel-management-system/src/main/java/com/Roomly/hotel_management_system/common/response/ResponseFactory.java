package com.Roomly.hotel_management_system.common.response;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

public class ResponseFactory {
        private ResponseFactory() {
        }

        public static <T> ResponseEntity<ApiResponse<T>> ok(
                        String message,
                        T data) {

                return ResponseEntity.ok(
                                ApiResponse.<T>builder()
                                                .message(message)
                                                .data(data)
                                                .build());

        }

        public static <T> ResponseEntity<ApiResponse<T>> created(
                        String message,
                        T data) {

                return ResponseEntity.status(HttpStatus.CREATED)
                                .body(
                                                ApiResponse.<T>builder()
                                                                .message(message)
                                                                .data(data)
                                                                .build());

        }

        public static ResponseEntity<Void> noContent() {

                return ResponseEntity.noContent().build();

        }

}
