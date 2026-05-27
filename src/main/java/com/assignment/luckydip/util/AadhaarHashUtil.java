package com.assignment.luckydip.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public final class AadhaarHashUtil {

    private AadhaarHashUtil() {
    }

    public static String hashAadhaar(String aadhaarId, String salt) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String input = aadhaarId + salt;
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }
}
