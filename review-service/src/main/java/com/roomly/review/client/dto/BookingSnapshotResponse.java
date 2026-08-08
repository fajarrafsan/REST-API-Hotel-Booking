package com.roomly.review.client.dto;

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
public class BookingSnapshotResponse {

    private Long id;
    private String bookingCode;
    private Long userId;
    private Long hotelId;
    private Long roomId;
    private String status;
    private String paymentStatus;
}
