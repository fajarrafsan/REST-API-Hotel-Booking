package com.payment_service.exception;

/**
 * The gateway has no transaction for this order yet.
 *
 * <p>Midtrans creates a Snap token immediately but only records a transaction
 * once the guest picks a payment method, so a status check before that answers
 * "Transaction doesn't exist". That is the normal state of a payment waiting to
 * be paid, not a gateway failure — kept separate from
 * {@link ExternalServiceException} so callers can tell the two apart.
 */
public class GatewayTransactionNotFoundException extends RuntimeException {
    public GatewayTransactionNotFoundException(String message) {
        super(message);
    }
}
