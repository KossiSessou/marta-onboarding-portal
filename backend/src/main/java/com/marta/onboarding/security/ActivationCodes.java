package com.marta.onboarding.security;

import java.security.SecureRandom;
import java.time.Duration;

/**
 * Activation codes and reset tokens (§7.1: "8-char single-use code, 14-day expiry").
 *
 * The alphabet omits 0/O/1/I/L so a code read off a printed or forwarded email cannot be
 * mistyped into a different valid code. 8 characters over a 31-symbol alphabet is ~40 bits,
 * which is only safe because it is single-use and short-lived — it still needs rate limiting on
 * the activation endpoint, which does not exist yet (see docs/evaluation.md H9).
 */
public final class ActivationCodes {

    private static final String ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 8;
    private static final SecureRandom RANDOM = new SecureRandom();

    public static final Duration ACTIVATION_TTL = Duration.ofDays(14);
    /** Reset tokens are for an account that already exists, so they live much shorter. */
    public static final Duration RESET_TTL = Duration.ofHours(1);

    private ActivationCodes() {}

    /** 8-char human-transcribable activation code. */
    public static String newActivationCode() {
        StringBuilder sb = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }

    /**
     * Reset tokens travel by link only, never typed, so they get full entropy rather than the
     * human-friendly 8-char form.
     */
    public static String newResetToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return java.util.HexFormat.of().formatHex(bytes);
    }
}
