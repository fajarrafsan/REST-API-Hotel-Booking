package com.payment_service.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

import org.springframework.stereotype.Component;

import com.payment_service.config.MidtransProperties;
import com.payment_service.exception.InvalidSignatureException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class MidtransSignatureVerifier {

    private final MidtransProperties midtransProperties;

    public void verify(String orderId, String statusCode, String grossAmount, String signatureKey) {
        log.debug("[SignatureVerifier] Started signature verification. OrderId: {}, StatusCode: {}, GrossAmount: {}", 
                orderId, statusCode, grossAmount);
        
        if (orderId == null || statusCode == null || grossAmount == null || signatureKey == null) {
            log.warn("[SignatureVerifier] Required signature fields are missing");
            throw new InvalidSignatureException("Missing webhook signature fields");
        }

        try {
            String raw = orderId + statusCode + grossAmount + midtransProperties.serverKey();

            MessageDigest digest = MessageDigest.getInstance("SHA-512");
            byte[] hash = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            String expectedSignature = HexFormat.of().formatHex(hash);

            if (!expectedSignature.equalsIgnoreCase(signatureKey)) {
                log.warn("[SignatureVerifier] Signature mismatch! Expecting: {}, Received: {}", expectedSignature, signatureKey);
                throw new InvalidSignatureException("Invalid Midtrans signature");
            }
            log.info("[SignatureVerifier] Midtrans webhook signature verified successfully for OrderId: {}", orderId);
        } catch (InvalidSignatureException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("[SignatureVerifier] Failed executing SHA-512 checks", ex);
            throw new InvalidSignatureException("Unable to verify Midtrans signature");
        }
    }
}
