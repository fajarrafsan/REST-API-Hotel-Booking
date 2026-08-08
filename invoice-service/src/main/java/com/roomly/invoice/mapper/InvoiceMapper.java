package com.roomly.invoice.mapper;

import java.util.List;

import org.springframework.stereotype.Component;

import com.roomly.invoice.dto.response.InvoiceEventResponse;
import com.roomly.invoice.dto.response.InvoiceItemResponse;
import com.roomly.invoice.dto.response.InvoiceResponse;
import com.roomly.invoice.dto.response.InvoiceSummaryResponse;
import com.roomly.invoice.model.Invoice;
import com.roomly.invoice.model.InvoiceEvent;
import com.roomly.invoice.model.InvoiceItem;

@Component
public class InvoiceMapper {

    public InvoiceResponse toResponse(Invoice invoice) {
        List<InvoiceItemResponse> items = invoice.getItems() == null
                ? List.of()
                : invoice.getItems().stream().map(this::toItemResponse).toList();

        return InvoiceResponse.builder()
                .id(invoice.getId())
                .invoiceNumber(invoice.getInvoiceNumber())
                .bookingId(invoice.getBookingId())
                .bookingCode(invoice.getBookingCode())
                .paymentId(invoice.getPaymentId())
                .paymentCode(invoice.getPaymentCode())
                .userId(invoice.getUserId())
                .hotelId(invoice.getHotelId())
                .roomId(invoice.getRoomId())
                .customerName(invoice.getCustomerName())
                .customerEmail(invoice.getCustomerEmail())
                .hotelName(invoice.getHotelName())
                .roomName(invoice.getRoomName())
                .invoiceDate(invoice.getInvoiceDate())
                .checkInDate(invoice.getCheckInDate())
                .checkOutDate(invoice.getCheckOutDate())
                .nightsCount(invoice.getNightsCount())
                .subtotalAmount(invoice.getSubtotalAmount())
                .taxAmount(invoice.getTaxAmount())
                .serviceFeeAmount(invoice.getServiceFeeAmount())
                .discountAmount(invoice.getDiscountAmount())
                .totalAmount(invoice.getTotalAmount())
                .currency(invoice.getCurrency())
                .paymentMethod(invoice.getPaymentMethod())
                .paidAt(invoice.getPaidAt())
                .status(invoice.getStatus())
                .issuedAt(invoice.getIssuedAt())
                .voidedAt(invoice.getVoidedAt())
                .voidReason(invoice.getVoidReason())
                .refundedAt(invoice.getRefundedAt())
                .items(items)
                .createdAt(invoice.getCreatedAt())
                .updatedAt(invoice.getUpdatedAt())
                .build();
    }

    public InvoiceSummaryResponse toSummaryResponse(Invoice invoice) {
        return InvoiceSummaryResponse.builder()
                .id(invoice.getId())
                .invoiceNumber(invoice.getInvoiceNumber())
                .bookingId(invoice.getBookingId())
                .bookingCode(invoice.getBookingCode())
                .userId(invoice.getUserId())
                .hotelId(invoice.getHotelId())
                .hotelName(invoice.getHotelName())
                .customerName(invoice.getCustomerName())
                .invoiceDate(invoice.getInvoiceDate())
                .checkInDate(invoice.getCheckInDate())
                .checkOutDate(invoice.getCheckOutDate())
                .totalAmount(invoice.getTotalAmount())
                .currency(invoice.getCurrency())
                .status(invoice.getStatus())
                .issuedAt(invoice.getIssuedAt())
                .createdAt(invoice.getCreatedAt())
                .build();
    }

    public InvoiceItemResponse toItemResponse(InvoiceItem item) {
        return InvoiceItemResponse.builder()
                .id(item.getId())
                .itemType(item.getItemType())
                .description(item.getDescription())
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .amount(item.getAmount())
                .build();
    }

    public InvoiceEventResponse toEventResponse(InvoiceEvent event) {
        return InvoiceEventResponse.builder()
                .id(event.getId())
                .fromStatus(event.getFromStatus())
                .toStatus(event.getToStatus())
                .eventType(event.getEventType())
                .message(event.getMessage())
                .createdAt(event.getCreatedAt())
                .build();
    }
}
