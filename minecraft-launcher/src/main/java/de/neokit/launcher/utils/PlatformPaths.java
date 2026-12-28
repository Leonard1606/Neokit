package de.neokit.launcher.utils;

import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class PlatformPaths {
    private static final String APP_DIRECTORY = "neokit";

    private PlatformPaths() {
    }

    public static boolean isLinux() {
        return System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("linux");
    }

    public static Path getConfigFile() {
        return isLinux() ? getConfigDirectory().resolve("config.json") : Paths.get("config.json");
    }

    public static Path getConfigDirectory() {
        return isLinux() ? xdgDirectory("XDG_CONFIG_HOME", ".config").resolve(APP_DIRECTORY) : Paths.get(".");
    }

    public static Path getDataDirectory(String child) {
        return isLinux()
                ? xdgDirectory("XDG_DATA_HOME", ".local/share").resolve(APP_DIRECTORY).resolve(child)
                : Paths.get(child);
    }

    public static Path getCacheDirectory(String child) {
        return isLinux()
                ? xdgDirectory("XDG_CACHE_HOME", ".cache").resolve(APP_DIRECTORY).resolve(child)
                : Paths.get(child);
    }

    public static Path getMinecraftDirectory() {
        return isLinux()
                ? xdgDirectory("XDG_DATA_HOME", ".local/share").resolve(APP_DIRECTORY).resolve("minecraft")
                : Paths.get("./minecraft");
    }

    public static Path getRuntimeDirectory(Path minecraftDirectory) {
        if (isLinux()) {
            return xdgDirectory("XDG_DATA_HOME", ".local/share").resolve(APP_DIRECTORY).resolve("runtime");
        }
        Path absolute = minecraftDirectory.toAbsolutePath().normalize();
        Path parent = absolute.getParent();
        return (parent != null ? parent : absolute).resolve("runtime");
    }

    public static Path getLogDirectory() {
        if (!isLinux()) return Paths.get("logs");
        return xdgDirectory("XDG_STATE_HOME", ".local/state").resolve(APP_DIRECTORY).resolve("logs");
    }

    public static Path getLauncherLogFile() {
        return getLogDirectory().resolve("neokit-launcher.log");
    }

    public static void openUrl(String url) throws IOException {
        if (isLinux()) {
            new ProcessBuilder("xdg-open", url).start();
        } else if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            try {
                Desktop.getDesktop().browse(URI.create(url));
            } catch (Exception e) {
                throw new IOException("Could not open URL: " + url, e);
            }
        } else {
            throw new IOException("Opening URLs is not supported on this system.");
        }
    }

    public static void openPath(Path path) throws IOException {
        if (isLinux()) {
            new ProcessBuilder("xdg-open", path.toAbsolutePath().toString()).start();
        } else if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
            Desktop.getDesktop().open(path.toFile());
        } else {
            throw new IOException("Opening folders is not supported on this system.");
        }
    }

    static Path xdgDirectory(String environmentVariable, String defaultHomePath) {
        return resolveXdgDirectory(System.getenv(environmentVariable), defaultHomePath,
                System.getProperty("user.home"));
    }

    static Path resolveXdgDirectory(String configured, String defaultHomePath, String userHome) {
        if (configured != null && !configured.isBlank()) {
            Path path = Paths.get(configured);
            if (path.isAbsolute()) return path.normalize();
        }
        return Paths.get(userHome, defaultHomePath).normalize();
    }
}
