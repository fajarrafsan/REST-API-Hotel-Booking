package com.roomly.invoice.service.impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.common.messaging.EventType;
import com.roomly.invoice.client.BookingInternalClient;
import com.roomly.invoice.client.HotelInternalClient;
import com.roomly.invoice.client.PaymentInternalClient;
import com.roomly.invoice.client.dto.BookingSnapshotResponse;
import com.roomly.invoice.client.dto.BookingSnapshotResponse.BookingGuestSnapshot;
import com.roomly.invoice.client.dto.BookingSnapshotResponse.BookingNightSnapshot;
import com.roomly.invoice.client.dto.HotelSummaryResponse;
import com.roomly.invoice.client.dto.PaymentSnapshotResponse;
import com.roomly.invoice.event.InvoiceEventPublisher;
import com.roomly.invoice.exception.BadRequestException;
import com.roomly.invoice.model.Invoice;
import com.roomly.invoice.model.InvoiceItem;
import com.roomly.invoice.model.InvoiceItemType;
import com.roomly.invoice.model.InvoiceStatus;
import com.roomly.invoice.repository.InvoiceRepository;
import com.roomly.invoice.service.InvoiceAuditRecorder;
import com.roomly.invoice.service.InvoiceGenerationService;
import com.roomly.invoice.service.InvoiceNumberGenerator;
import com.roomly.invoice.service.InvoiceWriter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Turns a settled payment into an invoice.
 *
 * <p>The amounts are copied from the booking as it stood when the guest paid
 * and are never recomputed, so a later change to room pricing leaves existing
 * invoices untouched. Generation is only allowed once the payment is PAID, and
 * one booking can only ever produce one invoice — enforced by a unique
 * constraint, not just by the pre-check, so concurrent deliveries of the same
 * event cannot both slip through.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InvoiceGenerationServiceImpl implements InvoiceGenerationService {

    private static final String PAID_STATUS = "PAID";

    private final InvoiceRepository invoiceRepository;
    private final InvoiceWriter invoiceWriter;
    private final InvoiceNumberGenerator invoiceNumberGenerator;
    private final InvoiceAuditRecorder invoiceAuditRecorder;
    private final InvoiceEventPublisher invoiceEventPublisher;
    private final BookingInternalClient bookingInternalClient;
    private final PaymentInternalClient paymentInternalClient;
    private final HotelInternalClient hotelInternalClient;

    @Override
    @Transactional
    public Invoice generateFromPayment(Long paymentId) {
        PaymentSnapshotResponse payment = paymentInternalClient.getPaymentById(paymentId);
        return generate(payment);
    }

    @Override
    @Transactional
    public Invoice generateFromBooking(Long bookingId) {
        PaymentSnapshotResponse payment = paymentInternalClient.getPaymentByBookingId(bookingId);
        return generate(payment);
    }

    private Invoice generate(PaymentSnapshotResponse payment) {
        if (!PAID_STATUS.equalsIgnoreCase(payment.getStatus())) {
            throw new BadRequestException(
                    "Invoice can only be issued for a PAID payment, but payment %s is %s"
                            .formatted(payment.getPaymentCode(), payment.getStatus()));
        }

        Long bookingId = payment.getBookingId();
        Invoice existing = invoiceRepository.findByBookingId(bookingId).orElse(null);
        if (existing != null) {
            log.info("[InvoiceGeneration] Booking {} already has invoice {}; skipping generation",
                    bookingId, existing.getInvoiceNumber());
            return existing;
        }

        BookingSnapshotResponse booking = bookingInternalClient.getBookingById(bookingId);
        Invoice invoice = buildInvoice(payment, booking);

        try {
            // Isolated TX: a unique collision rolls back only this insert, not the caller.
            invoice = invoiceWriter.saveNew(invoice);
        } catch (DataIntegrityViolationException ex) {
            log.info("[InvoiceGeneration] Concurrent invoice creation detected for booking {}; reusing existing",
                    bookingId);
            return invoiceRepository.findByBookingId(bookingId)
                    .orElseThrow(() -> ex);
        }

        invoiceAuditRecorder.record(invoice, null, "INVOICE_ISSUED",
                "Issued from payment " + payment.getPaymentCode());
        invoiceEventPublisher.publish(EventType.INVOICE_ISSUED, invoice);

        log.info("[InvoiceGeneration] Issued invoice {} for booking {} ({} {})",
                invoice.getInvoiceNumber(), booking.getBookingCode(),
                invoice.getCurrency(), invoice.getTotalAmount());
        return invoice;
    }

    private Invoice buildInvoice(PaymentSnapshotResponse payment, BookingSnapshotResponse booking) {
        LocalDate invoiceDate = LocalDate.now();
        BookingGuestSnapshot primaryGuest = resolvePrimaryGuest(booking);
        String roomName = booking.getRoomName() != null
                ? booking.getRoomName()
                : "Room #" + booking.getRoomId();

        Invoice invoice = Invoice.builder()
                .invoiceNumber(invoiceNumberGenerator.next(invoiceDate))
                .bookingId(booking.getId())
                .bookingCode(booking.getBookingCode())
                .paymentId(payment.getId())
                .paymentCode(payment.getPaymentCode())
                .userId(booking.getUserId())
                .hotelId(booking.getHotelId())
                .roomId(booking.getRoomId())
                .customerName(primaryGuest != null ? primaryGuest.getFullName() : null)
                .customerEmail(primaryGuest != null ? primaryGuest.getEmail() : null)
                .hotelName(resolveHotelName(booking))
                .roomName(roomName)
                .invoiceDate(invoiceDate)
                .checkInDate(booking.getCheckInDate())
                .checkOutDate(booking.getCheckOutDate())
                .nightsCount(booking.getNightsCount())
                .subtotalAmount(orZero(booking.getSubtotalAmount()))
                .taxAmount(orZero(booking.getTaxAmount()))
                .serviceFeeAmount(orZero(booking.getServiceFeeAmount()))
                .discountAmount(orZero(booking.getDiscountAmount()))
                .totalAmount(orZero(booking.getTotalAmount()))
                .currency(booking.getCurrency())
                .paymentMethod(payment.getPaymentMethod())
                .paidAt(payment.getPaidAt() != null ? payment.getPaidAt() : LocalDateTime.now())
                .status(InvoiceStatus.ISSUED)
                .issuedAt(LocalDateTime.now())
                .build();

        buildItems(booking, roomName).forEach(invoice::addItem);
        return invoice;
    }

    private List<InvoiceItem> buildItems(BookingSnapshotResponse booking, String roomName) {
        List<InvoiceItem> items = new ArrayList<>();
        int order = 0;

        List<BookingNightSnapshot> nights = booking.getNights() == null ? List.of() : booking.getNights();
        if (nights.isEmpty()) {
            // No per-night breakdown: one line whose unit price equals the amount.
            BigDecimal subtotal = orZero(booking.getSubtotalAmount());
            int nightsCount = booking.getNightsCount() == null || booking.getNightsCount() < 1
                    ? 1
                    : booking.getNightsCount();
            items.add(item(InvoiceItemType.ROOM_NIGHT,
                    "%s - %d night(s)".formatted(roomName, nightsCount),
                    BigDecimal.ONE,
                    subtotal,
                    subtotal,
                    order++));
        } else {
            for (BookingNightSnapshot night : nights) {
                BigDecimal price = orZero(night.getPricePerNight());
                items.add(item(InvoiceItemType.ROOM_NIGHT,
                        "%s - night of %s".formatted(roomName, night.getStayDate()),
                        BigDecimal.ONE, price, price, order++));
            }
        }

        if (isPositive(booking.getTaxAmount())) {
            items.add(item(InvoiceItemType.TAX, "Tax", BigDecimal.ONE,
                    booking.getTaxAmount(), booking.getTaxAmount(), order++));
        }
        if (isPositive(booking.getServiceFeeAmount())) {
            items.add(item(InvoiceItemType.SERVICE_FEE, "Service fee", BigDecimal.ONE,
                    booking.getServiceFeeAmount(), booking.getServiceFeeAmount(), order++));
        }
        if (isPositive(booking.getDiscountAmount())) {
            // Line amount is negative so the PDF sum matches the header total;
            // header discountAmount stays positive as a display figure.
            BigDecimal discount = booking.getDiscountAmount().negate();
            items.add(item(InvoiceItemType.DISCOUNT, "Discount", BigDecimal.ONE, discount, discount, order));
        }

        return items;
    }

    private InvoiceItem item(InvoiceItemType type, String description, BigDecimal quantity,
            BigDecimal unitPrice, BigDecimal amount, int sortOrder) {
        return InvoiceItem.builder()
                .itemType(type)
                .description(description)
                .quantity(quantity)
                .unitPrice(unitPrice)
                .amount(amount)
                .sortOrder(sortOrder)
                .build();
    }

    private BookingGuestSnapshot resolvePrimaryGuest(BookingSnapshotResponse booking) {
        if (booking.getGuests() == null || booking.getGuests().isEmpty()) {
            return null;
        }
        return booking.getGuests().stream()
                .filter(guest -> Boolean.TRUE.equals(guest.getIsPrimaryGuest()))
                .findFirst()
                .orElseGet(() -> booking.getGuests().get(0));
    }

    private String resolveHotelName(BookingSnapshotResponse booking) {
        if (booking.getHotelName() != null && !booking.getHotelName().isBlank()) {
            return booking.getHotelName();
        }
        try {
            HotelSummaryResponse hotel = hotelInternalClient.getHotelById(booking.getHotelId());
            return hotel != null ? hotel.getName() : null;
        } catch (Exception ex) {
            log.warn("[InvoiceGeneration] Could not resolve name for hotel {}: {}",
                    booking.getHotelId(), ex.getMessage());
            return null;
        }
    }

    private boolean isPositive(BigDecimal value) {
        return value != null && value.compareTo(BigDecimal.ZERO) > 0;
    }

    private BigDecimal orZero(BigDecimal value) {
        return Objects.requireNonNullElse(value, BigDecimal.ZERO);
    }
}
