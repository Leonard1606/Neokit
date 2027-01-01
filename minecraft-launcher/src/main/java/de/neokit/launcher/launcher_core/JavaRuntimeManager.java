package de.neokit.launcher.launcher_core;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.neokit.launcher.utils.DownloadUtils;
import de.neokit.launcher.utils.NeoKitLogger;
import de.neokit.launcher.utils.PlatformPaths;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermission;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Resolves a compatible Java runtime for the Minecraft version being launched.
 *
 * Old versions (pre-1.13, launchwrapper/Forge 1.8.9, LWJGL 2) cannot run on modern
 * JDKs. This manager determines the required Java major version (from the version
 * JSON's {@code javaVersion.majorVersion} field, or a heuristic for older manifests),
 * picks the newest compatible installed runtime, and downloads the required managed
 * runtime (Adoptium) when none compatible is available.
 */
public final class JavaRuntimeManager {

    private static final String ADOPTIUM_API = "https://api.adoptium.net/v3/binary/latest/%d/ga/%s/%s/jdk/hotspot/normal/eclipse";

    private JavaRuntimeManager() {
    }

    /**
     * Returns the path of a javaw/java binary suitable for the given Minecraft version.
     *
     * @param configuredJavaPath the user-configured Java path (may be {@code "auto"} or empty)
     * @param versionId          the version being launched (e.g. {@code "1.8.9"}, {@code "1.8.9-forge"})
     * @param mcDir              absolute Minecraft game directory
     */
    public static String resolveJavaPath(String configuredJavaPath, String versionId, Path mcDir) {
        int required = recommendedJavaMajor(versionId, mcDir);

        String configured = resolveConfiguredPath(configuredJavaPath);
        if (configured != null) {
            int configuredVersion = detectJavaMajor(configured);
            if (configuredVersion >= 8 && isCompatible(configuredVersion, required)) {
                NeoKitLogger.info("Using configured Java " + configuredVersion + " for " + versionId);
                return configured;
            }
            if (configuredVersion >= 8) {
                NeoKitLogger.info("Configured Java " + configuredVersion + " is not compatible with "
                        + versionId + " (requires Java " + required + ")");
            }
        }

        Optional<JavaDetector.JavaInstallation> installed = findInstalled(required);
        if (installed.isPresent()) {
            NeoKitLogger.info("Using installed Java " + installed.get().version() + " for " + versionId + ": " + installed.get().path());
            return installed.get().path();
        }

        Path managed = findManagedRuntime(mcDir, required);
        if (managed != null) {
            NeoKitLogger.info("Using managed Java " + required + " for " + versionId + ": " + managed);
            return managed.toAbsolutePath().toString();
        }

        try {
            Path downloaded = downloadRuntime(mcDir, required);
            NeoKitLogger.info("Downloaded managed Java " + required + " for " + versionId + ": " + downloaded);
            return downloaded.toAbsolutePath().toString();
        } catch (Exception e) {
            throw new IllegalStateException("No compatible Java runtime available for " + versionId
                    + " (requires Java " + required + "). The download failed: " + e.getMessage()
                    + " Install Java " + required + " or set the path in settings.", e);
        }
    }

    /**
     * Determines the Java major version recommended for the given Minecraft version.
     * Prefers the version JSON's {@code javaVersion.majorVersion}; falls back to a
     * heuristic based on the version id.
     */
    public static int recommendedJavaMajor(String versionId, Path mcDir) {
        if (versionId != null && mcDir != null) {
            Path versionDir = mcDir.resolve("versions").resolve(versionId);
            Path json = versionDir.resolve(versionId + ".json");
            if (Files.exists(json)) {
                try {
                    JsonObject root = JsonParser.parseString(Files.readString(json)).getAsJsonObject();
                    if (root.has("javaVersion") && root.getAsJsonObject("javaVersion").has("majorVersion")) {
                        int major = root.getAsJsonObject("javaVersion").get("majorVersion").getAsInt();
                        if (major >= 8) return major;
                    }
                } catch (Exception e) {
                    NeoKitLogger.warning("Failed to read javaVersion from " + json + ": " + e.getMessage());
                }
            }
        }
        return heuristicJavaMajor(versionId);
    }

    private static int heuristicJavaMajor(String versionId) {
        String id = versionId == null ? "" : versionId.toLowerCase();
        if (id.endsWith("-forge") || id.endsWith("-neoforge") || id.endsWith("-optifine")
                || id.endsWith("-fabric") || id.endsWith("-quilt")) {
            int idx = id.lastIndexOf('-');
            if (idx > 0) id = id.substring(0, idx);
        }
        if (id.startsWith("1.")) {
            String rest = id.substring(2);
            int dot = rest.indexOf('.');
            int minor;
            try {
                minor = dot < 0 ? Integer.parseInt(rest) : Integer.parseInt(rest.substring(0, dot));
            } catch (NumberFormatException e) {
                return 21;
            }
            if (minor < 17) return 8;
            if (minor == 17) return 16;
            if (minor == 18) return 17;
            if (minor <= 20) return 17;
            return 21;
        }
        return 21;
    }

    private static boolean isCompatible(int installedVersion, int required) {
        return switch (required) {
            case 8 -> installedVersion >= 8 && installedVersion <= 11;
            default -> installedVersion >= required;
        };
    }

    private static Optional<JavaDetector.JavaInstallation> findInstalled(int required) {
        List<JavaDetector.JavaInstallation> all = JavaDetector.detectAllJavaInstallations();
        return findNewestCompatible(all, required);
    }

    static Optional<JavaDetector.JavaInstallation> findNewestCompatible(
            List<JavaDetector.JavaInstallation> installations, int required) {
        return installations.stream()
                .filter(inst -> isCompatible(inst.version(), required))
                .max(java.util.Comparator.comparingInt(JavaDetector.JavaInstallation::version));
    }

    private static String resolveConfiguredPath(String configuredJavaPath) {
        if (configuredJavaPath == null || configuredJavaPath.isEmpty() || configuredJavaPath.equalsIgnoreCase("auto")) {
            return null;
        }
        Path p = Paths.get(configuredJavaPath);
        if (Files.exists(p)) return p.toAbsolutePath().toString();
        return null;
    }

    private static int detectJavaMajor(String javaPath) {
        if (javaPath == null || javaPath.isEmpty()) return 0;
        Path exe = Paths.get(javaPath);
        String javaExe = exe.toString();
        if (javaExe.endsWith("javaw.exe")) {
            javaExe = javaExe.substring(0, javaExe.length() - "javaw.exe".length()) + "java.exe";
        }
        try {
            Process p = new ProcessBuilder(javaExe, "-version").redirectErrorStream(true).start();
            String output = new String(p.getInputStream().readAllBytes());
            p.waitFor();
            return JavaDetector.parseJavaVersionString(output);
        } catch (Exception e) {
            NeoKitLogger.warning("Failed to detect Java version for " + javaPath + ": " + e.getMessage());
            return 0;
        }
    }

    private static Path runtimeRoot(Path mcDir) {
        return PlatformPaths.getRuntimeDirectory(mcDir);
    }

    private static Path findManagedRuntime(Path mcDir, int major) {
        Path root = runtimeRoot(mcDir).resolve("java-" + major);
        if (!Files.isDirectory(root)) return null;
        Path exe = findJavaExecutable(root);
        if (exe != null) return exe;
        try (var stream = Files.walk(root, 3)) {
            return stream.filter(JavaRuntimeManager::isJavaExecutable)
                    .findFirst().orElse(null);
        } catch (IOException e) {
            return null;
        }
    }

    private static Path findJavaExecutable(Path root) {
        List<String> names = System.getProperty("os.name", "").toLowerCase().contains("win")
                ? List.of("javaw.exe", "java.exe") : List.of("java");
        for (String name : names) {
            Path direct = root.resolve("bin").resolve(name);
            if (isJavaExecutable(direct)) return direct;
        }
        return null;
    }

    private static boolean isJavaExecutable(Path path) {
        if (!Files.isRegularFile(path)) return false;
        if (System.getProperty("os.name", "").toLowerCase().contains("win")) {
            String name = path.getFileName().toString().toLowerCase();
            return name.equals("java.exe") || name.equals("javaw.exe");
        }
        return path.getFileName().toString().equals("java") && Files.isExecutable(path);
    }

    private static Path downloadRuntime(Path mcDir, int major) throws IOException {
        String os = detectOs();
        String arch = detectArch();
        String url = String.format(ADOPTIUM_API, major, os, arch);
        NeoKitLogger.info("No compatible Java " + major + " found, downloading runtime: " + url);

        Path root = runtimeRoot(mcDir).resolve("java-" + major);
        Files.createDirectories(root);

        boolean windows = "windows".equals(os);
        Path archive = root.resolve("java-" + major + (windows ? ".zip" : ".tar.gz"));
        Exception lastError = null;
        for (int attempt = 1; attempt <= 3; attempt++) {
            Files.deleteIfExists(archive);
            try {
                DownloadUtils.downloadFile(url, archive).join();
            } catch (Exception e) {
                lastError = e;
                NeoKitLogger.warning("Java " + major + " download attempt " + attempt + "/3 failed: " + e.getMessage());
                Files.deleteIfExists(archive);
                continue;
            }

            try {
                if (windows) {
                    try (java.util.zip.ZipFile check = new java.util.zip.ZipFile(archive.toFile())) {
                        if (!check.entries().hasMoreElements()) {
                            throw new IOException("Downloaded archive is empty");
                        }
                    }
                } else {
                    try (var check = new java.util.zip.GZIPInputStream(Files.newInputStream(archive))) {
                        if (check.read() < 0) throw new IOException("Downloaded archive is empty");
                    }
                }
            } catch (Exception e) {
                lastError = e;
                NeoKitLogger.warning("Java " + major + " download attempt " + attempt + "/3 produced an invalid archive: " + e.getMessage());
                Files.deleteIfExists(archive);
                continue;
            }

            try {
                if (windows) {
                    extractZip(archive, root);
                } else {
                    extractTarGz(archive, root);
                    makeRuntimeExecutablesRunnable(root);
                }
            } catch (Exception e) {
                lastError = e;
                NeoKitLogger.warning("Java " + major + " extraction attempt " + attempt + "/3 failed: " + e.getMessage());
                Files.deleteIfExists(archive);
                continue;
            }

            Path exe = findManagedRuntime(mcDir, major);
            if (exe != null) {
                return exe;
            }
            lastError = new IOException("No Java executable found in extracted runtime");
        }
        throw new IOException("Failed to obtain Java " + major + " runtime after 3 attempts", lastError);
    }

    private static void extractZip(Path zip, Path target) throws IOException {
        NeoKitLogger.info("Extracting Java runtime to " + target);
        try (ZipFile zipFile = new ZipFile(zip.toFile())) {
            var entries = zipFile.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                Path out = target.resolve(entry.getName()).normalize();
                if (!out.startsWith(target)) continue;
                if (entry.isDirectory()) {
                    Files.createDirectories(out);
                } else {
                    Files.createDirectories(out.getParent());
                    try (InputStream in = zipFile.getInputStream(entry)) {
                        Files.copy(in, out, StandardCopyOption.REPLACE_EXISTING);
                    }
                }
            }
        }
        NeoKitLogger.info("Extracted Java runtime to " + target);
    }

    private static void extractTarGz(Path archive, Path target) throws IOException {
        NeoKitLogger.info("Extracting Java runtime to " + target);
        Process process = new ProcessBuilder("tar", "-xzf", archive.toAbsolutePath().toString(),
                "-C", target.toAbsolutePath().toString())
                .redirectErrorStream(true)
                .start();
        String output = new String(process.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).trim();
        try {
            int exitCode = process.waitFor();
            if (exitCode != 0) {
                throw new IOException("tar failed with exit code " + exitCode
                        + (output.isEmpty() ? "" : ": " + output));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while extracting Java runtime", e);
        }
        NeoKitLogger.info("Extracted Java runtime to " + target);
    }

    static void makeRuntimeExecutablesRunnable(Path root) throws IOException {
        try (var paths = Files.walk(root)) {
            for (Path path : paths.filter(Files::isRegularFile).toList()) {
                Path relative = root.relativize(path);
                boolean inBin = relative.getNameCount() > 1
                        && relative.getName(relative.getNameCount() - 2).toString().equals("bin");
                boolean spawnHelper = path.getFileName().toString().equals("jspawnhelper");
                if (!inBin && !spawnHelper) continue;

                try {
                    EnumSet<PosixFilePermission> permissions =
                            EnumSet.copyOf(Files.getPosixFilePermissions(path));
                    permissions.add(PosixFilePermission.OWNER_EXECUTE);
                    Files.setPosixFilePermissions(path, permissions);
                } catch (UnsupportedOperationException e) {
                    if (!path.toFile().setExecutable(true, true) && !Files.isExecutable(path)) {
                        throw new IOException("Could not make runtime executable: " + path, e);
                    }
                }
            }
        }
    }

    private static String detectOs() {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("win")) return "windows";
        if (os.contains("mac") || os.contains("darwin")) return "mac";
        return "linux";
    }

    private static String detectArch() {
        String arch = System.getProperty("os.arch", "").toLowerCase();
        if (arch.contains("aarch64") || arch.contains("arm64")) return "aarch64";
        return "x64";
    }
}
