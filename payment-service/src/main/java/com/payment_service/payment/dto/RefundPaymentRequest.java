package com.payment_service.payment.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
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
public class RefundPaymentRequest {

    @DecimalMin(value = "0.0", inclusive = false, message = "Refund amount must be greater than 0")
    private BigDecimal amount;

    @Size(max = 500)
    private String reason;

    /**
     * ADMIN-only override to refund while booking is still active.
     * Requires a non-blank {@link #reason}. Ignored on internal refund calls.
     */
    private Boolean force;
}
