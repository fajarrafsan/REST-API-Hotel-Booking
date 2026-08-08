package com.payment_service.payment.mapper;

import org.springframework.stereotype.Component;

import com.payment_service.payment.dto.CreatePaymentRequest;
import com.payment_service.payment.dto.CreatePaymentResponse;
import com.payment_service.payment.dto.PaymentResponse;
import com.payment_service.payment.models.GatewayType;
import com.payment_service.payment.models.Payment;
import com.payment_service.payment.models.PaymentStatus;

@Component
public class PaymentMapper {

    public Payment toEntity(CreatePaymentRequest request, String paymentCode, String orderId) {
        return Payment.builder()
                .paymentCode(paymentCode)
                .bookingId(request.getBookingId())
                .bookingCode(request.getBookingCode())
                .userId(request.getUserId())
                .hotelId(request.getHotelId())
                .roomId(request.getRoomId())
                .gateway(GatewayType.MIDTRANS)
                .paymentMethod("SNAP")
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .status(PaymentStatus.PENDING)
                .orderId(orderId)
                .build();
    }

    public CreatePaymentResponse toCreateResponse(Payment payment) {
        return CreatePaymentResponse.builder()
                .paymentId(payment.getId())
                .paymentCode(payment.getPaymentCode())
                .orderId(payment.getOrderId())
                .gateway(payment.getGateway())
                .snapToken(payment.getSnapToken())
                .redirectUrl(payment.getRedirectUrl())
                .status(payment.getStatus())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .createdAt(payment.getCreatedAt())
                .build();
    }

    public PaymentResponse toResponse(Payment payment) {
        return PaymentResponse.builder()
                .id(payment.getId())
                .paymentCode(payment.getPaymentCode())
                .bookingId(payment.getBookingId())
                .bookingCode(payment.getBookingCode())
                .userId(payment.getUserId())
                .hotelId(payment.getHotelId())
                .roomId(payment.getRoomId())
                .gateway(payment.getGateway())
                .paymentMethod(payment.getPaymentMethod())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .status(payment.getStatus())
                .transactionId(payment.getTransactionId())
                .orderId(payment.getOrderId())
                .snapToken(payment.getSnapToken())
                .redirectUrl(payment.getRedirectUrl())
                .paidAt(payment.getPaidAt())
                .expiredAt(payment.getExpiredAt())
                .cancelledAt(payment.getCancelledAt())
                .refundedAt(payment.getRefundedAt())
                .failureReason(payment.getFailureReason())
                .createdAt(payment.getCreatedAt())
                .updatedAt(payment.getUpdatedAt())
                .build();
    }
}