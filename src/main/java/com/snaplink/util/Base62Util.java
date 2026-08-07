package com.snaplink.util;

import java.security.SecureRandom;

public class Base62Util {

    private static final String CHARACTERS = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int DEFAULT_CODE_LENGTH = 7;

    private Base62Util() {
        // Prevent instantiation
    }

    /**
     * Generates a secure random alphanumeric short code of default length 7.
     *
     * @return Generated short code
     */
    public static String generateShortCode() {
        return generateShortCode(DEFAULT_CODE_LENGTH);
    }

    /**
     * Generates a secure random alphanumeric short code of a specific length.
     *
     * @param length Length of the short code
     * @return Generated short code
     */
    public static String generateShortCode(int length) {
        if (length < 6 || length > 8) {
            length = DEFAULT_CODE_LENGTH;
        }
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(CHARACTERS.charAt(RANDOM.nextInt(CHARACTERS.length())));
        }
        return sb.toString();
    }
}
