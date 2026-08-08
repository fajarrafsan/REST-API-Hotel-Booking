package com.booking_service.booking.cancellation.policy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import org.springframework.stereotype.Component;

import com.booking_service.booking.cancellation.model.RefundStatus;
import com.booking_service.booking.model.Booking;
import com.booking_service.booking.model.BookingNight;
import com.booking_service.booking.model.PaymentStatus;

@Component
public class CancellationPolicyEvaluator {

    public CancellationPolicyEvaluation evaluate(Booking booking, CancellationPolicySnapshot snapshot) {
        BigDecimal total = nullSafe(booking.getTotalAmount());

        if (booking.getPaymentStatus() != PaymentStatus.PAID) {
            return CancellationPolicyEvaluation.builder()
                    .refundable(false)
                    .cancellationFeeAmount(BigDecimal.ZERO)
                    .refundAmount(BigDecimal.ZERO)
                    .refundStatus(RefundStatus.NOT_REQUIRED)
                    .build();
        }

        CancellationPolicySnapshot policy = snapshot != null ? snapshot : nonRefundableDefault();

        if (!policy.isRefundable()) {
            return CancellationPolicyEvaluation.builder()
                    .refundable(false)
                    .cancellationFeeAmount(total)
                    .refundAmount(BigDecimal.ZERO)
                    .refundStatus(RefundStatus.NOT_REQUIRED)
                    .build();
        }

        long daysUntilCheckIn = ChronoUnit.DAYS.between(LocalDate.now(), booking.getCheckInDate());
        boolean withinFreeWindow = daysUntilCheckIn >= policy.getFreeCancelDays();

        if (withinFreeWindow) {
            return CancellationPolicyEvaluation.builder()
                    .refundable(true)
                    .cancellationFeeAmount(BigDecimal.ZERO)
                    .refundAmount(total)
                    .refundStatus(RefundStatus.PENDING)
                    .build();
        }

        return applyFeeAfterCutoff(booking, policy, total);
    }

    private CancellationPolicyEvaluation applyFeeAfterCutoff(
            Booking booking,
            CancellationPolicySnapshot policy,
            BigDecimal total
    ) {
        String feeType = policy.getFeeType() == null ? "FULL" : policy.getFeeType().trim().toUpperCase();

        return switch (feeType) {
            case "NONE" -> CancellationPolicyEvaluation.builder()
                    .refundable(true)
                    .cancellationFeeAmount(BigDecimal.ZERO)
                    .refundAmount(total)
                    .refundStatus(RefundStatus.PENDING)
                    .build();
            case "PERCENT" -> {
                // Null feeValue is unsafe (would become 0% = full refund) — treat as FULL.
                if (policy.getFeeValue() == null) {
                    yield CancellationPolicyEvaluation.builder()
                            .refundable(false)
                            .cancellationFeeAmount(total)
                            .refundAmount(BigDecimal.ZERO)
                            .refundStatus(RefundStatus.NOT_REQUIRED)
                            .build();
                }
                BigDecimal percent = policy.getFeeValue();
                BigDecimal fee = total.multiply(percent)
                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                if (fee.compareTo(total) > 0) {
                    fee = total;
                }
                BigDecimal refund = total.subtract(fee).max(BigDecimal.ZERO);
                yield CancellationPolicyEvaluation.builder()
                        .refundable(refund.compareTo(BigDecimal.ZERO) > 0)
                        .cancellationFeeAmount(fee)
                        .refundAmount(refund)
                        .refundStatus(refund.compareTo(BigDecimal.ZERO) > 0
                                ? RefundStatus.PENDING
                                : RefundStatus.NOT_REQUIRED)
                        .build();
            }
            case "FIRST_NIGHT" -> {
                BigDecimal firstNight = resolveFirstNightAmount(booking);
                BigDecimal fee = firstNight.min(total);
                BigDecimal refund = total.subtract(fee).max(BigDecimal.ZERO);
                yield CancellationPolicyEvaluation.builder()
                        .refundable(refund.compareTo(BigDecimal.ZERO) > 0)
                        .cancellationFeeAmount(fee)
                        .refundAmount(refund)
                        .refundStatus(refund.compareTo(BigDecimal.ZERO) > 0
                                ? RefundStatus.PENDING
                                : RefundStatus.NOT_REQUIRED)
                        .build();
            }
            default -> CancellationPolicyEvaluation.builder()
                    .refundable(false)
                    .cancellationFeeAmount(total)
                    .refundAmount(BigDecimal.ZERO)
                    .refundStatus(RefundStatus.NOT_REQUIRED)
                    .build();
        };
    }

    private BigDecimal resolveFirstNightAmount(Booking booking) {
        if (booking.getNights() != null && !booking.getNights().isEmpty()) {
            return booking.getNights().stream()
                    .sorted((a, b) -> a.getStayDate().compareTo(b.getStayDate()))
                    .map(BookingNight::getPricePerNight)
                    .filter(price -> price != null)
                    .findFirst()
                    .orElseGet(() -> estimateFirstNightFromTotal(booking));
        }
        return estimateFirstNightFromTotal(booking);
    }

    private BigDecimal estimateFirstNightFromTotal(Booking booking) {
        BigDecimal total = nullSafe(booking.getTotalAmount());
        Integer nights = booking.getNightsCount();
        if (nights != null && nights > 0) {
            return total.divide(BigDecimal.valueOf(nights), 2, RoundingMode.HALF_UP);
        }
        return total;
    }

    private CancellationPolicySnapshot nonRefundableDefault() {
        return CancellationPolicySnapshot.builder()
                .refundable(false)
                .freeCancelDays(0)
                .feeType("FULL")
                .feeValue(BigDecimal.ZERO)
                .build();
    }

    private BigDecimal nullSafe(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
