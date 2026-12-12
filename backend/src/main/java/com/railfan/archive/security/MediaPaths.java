package com.railfan.archive.security;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/** Turns a stored relative file path into a real file, but only inside the media folder. */
public final class MediaPaths {

    private MediaPaths() {}

    /** Empty if the path escapes the root (../, absolute paths, symlinks out). Does not require the file to exist. */
    public static Optional<Path> resolveInside(Path root, String relative) {
        if (relative == null || relative.isBlank() || relative.indexOf('\0') >= 0) return Optional.empty();
        try {
            Path realRoot = root.toRealPath();
            Path candidate = realRoot.resolve(relative).normalize();
            if (!candidate.startsWith(realRoot)) return Optional.empty();
            if (Files.exists(candidate)) {
                // Follow symlinks: the real target must also be inside the root.
                if (!candidate.toRealPath().startsWith(realRoot)) return Optional.empty();
            }
            return Optional.of(candidate);
        } catch (IOException | RuntimeException e) {
            return Optional.empty();
        }
    }
}
