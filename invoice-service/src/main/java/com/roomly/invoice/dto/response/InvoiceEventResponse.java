package com.roomly.invoice.dto.response;

import java.time.LocalDateTime;

import com.roomly.invoice.model.InvoiceStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InvoiceEventResponse {

    private Long id;
    private InvoiceStatus fromStatus;
    private InvoiceStatus toStatus;
    private String eventType;
    private String message;
    private LocalDateTime createdAt;
}
