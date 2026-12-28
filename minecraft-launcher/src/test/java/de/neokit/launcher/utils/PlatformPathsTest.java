package de.neokit.launcher.utils;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlatformPathsTest {

    @Test
    void usesAbsoluteXdgPathWhenConfigured() {
        assertEquals(Path.of("/mnt/data/config").normalize(),
                PlatformPaths.resolveXdgDirectory("/mnt/data/config", ".config", "/home/player"));
    }

    @Test
    void fallsBackToXdgDefaultForMissingOrRelativeOverride() {
        Path expected = Path.of("/home/player/.config").normalize();
        assertEquals(expected, PlatformPaths.resolveXdgDirectory(null, ".config", "/home/player"));
        assertEquals(expected, PlatformPaths.resolveXdgDirectory("relative/path", ".config", "/home/player"));
    }
}
