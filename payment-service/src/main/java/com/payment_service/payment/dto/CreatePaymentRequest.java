package com.payment_service.payment.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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
public class CreatePaymentRequest {

    @NotNull(message = "Booking id is required")
    private Long bookingId;

    @NotBlank(message = "Booking code is required")
    @Size(max = 50)
    private String bookingCode;

    @NotNull(message = "User id is required")
    private Long userId;

    @NotNull(message = "Hotel id is required")
    private Long hotelId;

    @NotNull(message = "Room id is required")
    private Long roomId;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Amount must be greater than 0")
    private BigDecimal amount;

    @NotBlank(message = "Currency is required")
    @Size(max = 3)
    private String currency;

    @NotBlank(message = "Customer name is required")
    @Size(max = 150)
    private String customerName;

    @Size(max = 150)
    private String customerEmail;

    @Size(max = 30)
    private String customerPhone;
}