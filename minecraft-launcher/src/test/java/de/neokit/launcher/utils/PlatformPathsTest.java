package de.neokit.launcher.utils;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlatformPathsTest {

    @Test
    @EnabledOnOs(OS.LINUX)
    void usesAbsoluteXdgPathWhenConfigured() {
        assertEquals(Path.of("/mnt/data/config").normalize(),
                PlatformPaths.resolveXdgDirectory("/mnt/data/config", ".config", "/home/player"));
    }

    @Test
    @EnabledOnOs(OS.LINUX)
    void fallsBackToXdgDefaultForMissingOrRelativeOverride() {
        Path expected = Path.of("/home/player/.config").normalize();
        assertEquals(expected, PlatformPaths.resolveXdgDirectory(null, ".config", "/home/player"));
        assertEquals(expected, PlatformPaths.resolveXdgDirectory("relative/path", ".config", "/home/player"));
    }
}
