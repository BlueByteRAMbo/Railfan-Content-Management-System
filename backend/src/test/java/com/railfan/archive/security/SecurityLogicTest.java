package com.railfan.archive.security;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class SecurityLogicTest {

    @Test
    void weakSecretsAreRejected() {
        assertThrows(IllegalStateException.class, () -> SecretCheck.requireStrong(null));
        assertThrows(IllegalStateException.class, () -> SecretCheck.requireStrong("short"));
        assertThrows(IllegalStateException.class, () ->
            SecretCheck.requireStrong("generate-a-very-long-random-secret-key-here-at-least-256-bits"));
        assertThrows(IllegalStateException.class, () ->
            SecretCheck.requireStrong("change-me-in-production-use-256-bit-key!!"));
        assertDoesNotThrow(() -> SecretCheck.requireStrong("q8Zr2mT0vXb9LkP4sW7eYc1HnJd6GfAu3oIi5BtVxRM"));
    }

    @Test
    void lockoutIsPerUserAndIpAndExpires() {
        AtomicLong now = new AtomicLong(0);
        var t = new LoginAttemptTracker(3, 1000, now::get);
        t.recordFailure("u|1"); t.recordFailure("u|1");
        assertFalse(t.isBlocked("u|1"));
        t.recordFailure("u|1");
        assertTrue(t.isBlocked("u|1"));
        assertFalse(t.isBlocked("u|2"));       // same user from another address
        now.set(1001);
        assertFalse(t.isBlocked("u|1"));       // window passed
    }

    @Test
    void mediaPathsCannotEscapeTheRoot() throws Exception {
        Path root = Files.createTempDirectory("media");
        Path outside = Files.createTempDirectory("secret");
        Files.writeString(outside.resolve("passwd"), "x");

        assertTrue(MediaPaths.resolveInside(root, "2026/a.mp4").isPresent());
        assertTrue(MediaPaths.resolveInside(root, "../" + outside.getFileName() + "/passwd").isEmpty());
        assertTrue(MediaPaths.resolveInside(root, outside.resolve("passwd").toString()).isEmpty());
        assertTrue(MediaPaths.resolveInside(root, "").isEmpty());
        assertTrue(MediaPaths.resolveInside(root, "a\0b").isEmpty());
    }

    @Test
    void mediaPathsDoNotFollowSymlinksOut() throws Exception {
        Path root = Files.createTempDirectory("media");
        Path outside = Files.createTempDirectory("secret");
        Files.writeString(outside.resolve("passwd"), "x");
        try {
            Files.createSymbolicLink(root.resolve("link"), outside);
        } catch (Exception e) {
            Assumptions.abort("Cannot create symlinks here (Windows without developer mode)");
        }
        assertTrue(MediaPaths.resolveInside(root, "link/passwd").isEmpty());
    }
}
