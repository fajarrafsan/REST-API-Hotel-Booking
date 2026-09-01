package com.payment_service.payment.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.common.security.jwt.UserPrincipal;
import com.payment_service.payment.models.Payment;

import lombok.extern.slf4j.Slf4j;

/**
 * Authentication / authorization helpers for payment APIs.
 */
@Slf4j
@Component
public class PaymentAccessGuard {

    public UserPrincipal requireAuthenticatedPrincipal() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("User is not authenticated");
        }
        Object principalObj = authentication.getPrincipal();
        if (!(principalObj instanceof UserPrincipal principal)) {
            log.warn("[PaymentService] Authentication principal is not UserPrincipal: {}", principalObj);
            throw new AccessDeniedException("Invalid authentication details");
        }
        return principal;
    }

    public UserPrincipal requireStaffActor(String action) {
        UserPrincipal principal = requireAuthenticatedPrincipal();
        String role = principal.getRole();
        if ("ADMIN".equalsIgnoreCase(role) || "RECEPTIONIST".equalsIgnoreCase(role)) {
            return principal;
        }
        throw new AccessDeniedException("Only staff can " + action);
    }

    public void validatePaymentOwnership(Payment payment) {
        validatePaymentOwnership(payment, requireAuthenticatedPrincipal());
    }

    public void validatePaymentOwnership(Payment payment, UserPrincipal principal) {
        String role = principal.getRole() == null ? "" : principal.getRole().trim().toUpperCase();
        boolean allowed = switch (role) {
            case "ADMIN" -> true;
            case "RECEPTIONIST" -> principal.getHotelId() != null
                    && principal.getHotelId().equals(payment.getHotelId());
            case "CUSTOMER" -> principal.getUserId() != null
                    && principal.getUserId().equals(payment.getUserId());
            default -> false;
        };

        if (!allowed) {
            log.warn(
                    "[PaymentService] Denied userId={} role={} hotelId={} access to paymentId={} ownerId={} hotelId={}",
                    principal.getUserId(), role, principal.getHotelId(), payment.getId(), payment.getUserId(),
                    payment.getHotelId());
            throw new AccessDeniedException("You are not authorized to access this payment");
        }
    }

    public boolean isInternalRequest() {
        var attributes = RequestContextHolder.getRequestAttributes();
        if (!(attributes instanceof ServletRequestAttributes servletAttrs)) {
            return false;
        }
        String uri = servletAttrs.getRequest().getRequestURI();
        return uri != null && uri.contains("/api/internal/");
    }
}
