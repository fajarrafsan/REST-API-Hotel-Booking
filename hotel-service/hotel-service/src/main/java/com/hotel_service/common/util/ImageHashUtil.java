package com.hotel_service.common.util;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import com.hotel_service.exception.InvalidFileException;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public final class ImageHashUtil {

    private static final String ALGORITHM = "SHA-256";
    private static final HexFormat HEX_FORMAT = HexFormat.of().withUpperCase();

    private ImageHashUtil() {
    }

    public static String computeSha256(byte[] fileBytes) {
        if (fileBytes == null || fileBytes.length == 0) {
            log.warn("[ImageHashUtil] Attempted to compute hash for empty/null bytes");
            throw new InvalidFileException("File content is empty");
        }

        try {
            MessageDigest digest = MessageDigest.getInstance(ALGORITHM);
            byte[] hashBytes = digest.digest(fileBytes);
            return HEX_FORMAT.formatHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            log.error("[ImageHashUtil] SHA-256 algorithm not available", e);
            throw new InvalidFileException("Hash algorithm unavailable: " + e.getMessage());
        }
    }
}