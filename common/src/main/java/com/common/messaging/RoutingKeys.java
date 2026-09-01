package com.common.messaging;

public final class RoutingKeys {

    public static final String EXCHANGE = "roomly.events";

    public static final String BOOKING_CREATED = "booking.created";
    public static final String BOOKING_CONFIRMED = "booking.confirmed";
    public static final String BOOKING_CANCELLED = "booking.cancelled";
    public static final String BOOKING_EXPIRED = "booking.expired";
    public static final String BOOKING_NO_SHOW = "booking.noshow";

    public static final String PAYMENT_CREATED = "payment.created";
    public static final String PAYMENT_SUCCESS = "payment.success";
    public static final String PAYMENT_FAILED = "payment.failed";
    public static final String PAYMENT_EXPIRED = "payment.expired";
    public static final String PAYMENT_CANCELLED = "payment.cancelled";
    public static final String REFUND_REQUESTED = "refund.requested";
    public static final String REFUND_SUCCESS = "refund.success";
    public static final String REFUND_FAILED = "refund.failed";

    public static final String INVOICE_ISSUED = "invoice.issued";
    public static final String INVOICE_VOIDED = "invoice.voided";
    public static final String INVOICE_REFUNDED = "invoice.refunded";

    public static final String STAY_CHECKIN_REMINDER = "stay.checkin.reminder";
    public static final String STAY_CHECKIN_SUCCESS = "stay.checkin.success";
    public static final String STAY_CHECKOUT_REMINDER = "stay.checkout.reminder";
    public static final String STAY_CHECKOUT_SUCCESS = "stay.checkout.success";

    public static final String HOUSEKEEPING_TASK_CREATED = "housekeeping.task.created";
    public static final String HOUSEKEEPING_TASK_STARTED = "housekeeping.task.started";
    public static final String HOUSEKEEPING_TASK_COMPLETED = "housekeeping.task.completed";
    public static final String ROOM_READY = "housekeeping.room.ready";

    public static final String REVIEW_CREATED = "review.created";
    public static final String REVIEW_HIDDEN = "review.hidden";
    public static final String REVIEW_DELETED = "review.deleted";

    private RoutingKeys() {
    }
}
