package com.room_service.room.model.room_policy;

/**
 * How the cancellation fee is calculated after the free-cancel window ends.
 */
public enum RefundFeeType {
    /** No fee — full refund even after the free window (rare). */
    NONE,
    /** Fee is a percentage of the booking total ({@code feeValue}). */
    PERCENT,
    /** Entire booking is forfeited — refund amount becomes zero. */
    FULL,
    /** Fee equals the first night's price. */
    FIRST_NIGHT
}
