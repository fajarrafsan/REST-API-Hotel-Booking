package com.booking_service.client.dto;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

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
@JsonIgnoreProperties(ignoreUnknown = true)
public class RefundPolicyResponse {

    private Long roomId;
    private Long policyId;
    private String title;
    private String description;
    private Boolean isRefundable;
    private Integer freeCancelDays;
    private String feeType;
    private BigDecimal feeValue;
}
