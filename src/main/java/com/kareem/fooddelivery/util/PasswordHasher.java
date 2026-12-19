package com.kareem.fooddelivery.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** Utility for producing SHA-256 password digests used by the current application. */
public final class PasswordHasher {
    private PasswordHasher() { }

    /**
     * Hashes a string with SHA-256 and returns its lowercase hexadecimal representation.
     *
     * @param input value to hash
     * @return hexadecimal SHA-256 digest
     */
    public static String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
