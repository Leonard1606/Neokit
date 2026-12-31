package de.neokit.launcher.utils;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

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
            runXdgOpen(url);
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
            runXdgOpen(path.toAbsolutePath().toString());
        } else if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
            Desktop.getDesktop().open(path.toFile());
        } else {
            throw new IOException("Opening folders is not supported on this system.");
        }
    }

    public static Optional<Path> findExecutable(String executable) {
        String path = System.getenv("PATH");
        if (path == null || path.isBlank()) {
            return Optional.empty();
        }
        for (String directory : path.split(java.util.regex.Pattern.quote(File.pathSeparator))) {
            if (!directory.isBlank()) {
                Path candidate = Path.of(directory).resolve(executable);
                if (Files.isRegularFile(candidate) && Files.isExecutable(candidate)) {
                    return Optional.of(candidate);
                }
            }
        }
        return Optional.empty();
    }

    private static void runXdgOpen(String target) throws IOException {
        if (findExecutable("xdg-open").isEmpty()) {
            throw new IOException("xdg-open is missing. Install xdg-utils (e.g. 'sudo pacman -S xdg-utils') "
                    + "or open the file manually: " + target);
        }
        try {
            Process process = new ProcessBuilder("xdg-open", target).start();
            if (!process.waitFor(10, TimeUnit.SECONDS)) {
                // Still running: the desktop application was launched successfully.
                return;
            }
            if (process.exitValue() != 0) {
                throw new IOException("xdg-open failed (exit code " + process.exitValue()
                        + "). No handler may be registered for this file type, or no desktop session is available."
                        + " Target: " + target);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Opening was interrupted: " + target, e);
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
