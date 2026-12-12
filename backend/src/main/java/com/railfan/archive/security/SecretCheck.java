package com.railfan.archive.security;

import java.nio.charset.StandardCharsets;
import java.util.List;

/** Refuses to start the app with a missing, short or copied-from-the-example JWT secret. */
public final class SecretCheck {

    private static final List<String> PLACEHOLDERS =
        List.of("generate-a-very-long", "change_me", "change-me", "changeme", "your_", "secret-key-here", "<long-random");

    private SecretCheck() {}

    public static void requireStrong(String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("JWT_SECRET is not set");
        }
        if (secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET must be at least 32 bytes (256 bits)");
        }
        String lower = secret.toLowerCase();
        for (String p : PLACEHOLDERS) {
            if (lower.contains(p)) {
                throw new IllegalStateException("JWT_SECRET still looks like the example value. Generate a random one.");
            }
        }
    }
}
