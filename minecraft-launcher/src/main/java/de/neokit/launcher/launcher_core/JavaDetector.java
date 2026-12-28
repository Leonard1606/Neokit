package de.neokit.launcher.launcher_core;

import de.neokit.launcher.utils.NeoKitLogger;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class JavaDetector {

    private static final Pattern VERSION_PATTERN = Pattern.compile("version \"([0-9][^\"]*)\"");
    private static final int MIN_JAVA_VERSION = 8;
    private static final Map<String, Optional<String>> detectionCache = new ConcurrentHashMap<>();

    public static Optional<String> detectJavaPath() {
        return detectJavaPath(true);
    }

    public static Optional<String> detectJavaPath(boolean useCache) {
        String cacheKey = System.getProperty("os.name", "").toLowerCase();
        if (useCache && detectionCache.containsKey(cacheKey)) {
            return detectionCache.get(cacheKey);
        }

        Optional<String> result;
        String os = System.getProperty("os.name", "").toLowerCase();

        if (os.contains("win")) {
            result = detectWindows();
        } else if (os.contains("mac")) {
            result = detectMac();
        } else {
            result = detectLinux();
        }

        if (useCache) {
            detectionCache.put(cacheKey, result);
        }
        return result;
    }

    public static List<JavaInstallation> detectAllJavaInstallations() {
        List<JavaInstallation> installations = new ArrayList<>();
        String os = System.getProperty("os.name", "").toLowerCase();

        if (os.contains("win")) {
            installations.addAll(detectAllWindows());
        } else if (os.contains("mac")) {
            installations.addAll(detectAllMac());
        } else {
            installations.addAll(detectAllLinux());
        }

        installations.sort(Comparator.comparingInt(JavaInstallation::version).reversed());
        return installations;
    }

    private static void scanJavaHomes(Path root, List<JavaInstallation> installations) {
        if (!Files.isDirectory(root)) {
            return;
        }
        try (var stream = Files.list(root)) {
            stream.filter(Files::isDirectory)
                    .forEach(home -> checkJavaExe(home.resolve("bin").resolve("java"), installations));
        } catch (Exception e) {
            NeoKitLogger.debug("Failed to scan Java installations in " + root + ": " + e.getMessage());
        }
    }

    private static Optional<String> detectWindows() {
        return detectAllWindows().stream()
            .filter(inst -> inst.version >= MIN_JAVA_VERSION)
            .map(JavaInstallation::path)
            .findFirst();
    }

    private static List<JavaInstallation> detectAllWindows() {
        List<JavaInstallation> installations = new ArrayList<>();

        // 1. JAVA_HOME
        String javaHome = System.getenv("JAVA_HOME");
        if (javaHome != null) {
            checkJavaExe(Paths.get(javaHome, "bin", "javaw.exe"), installations);
            checkJavaExe(Paths.get(javaHome, "bin", "java.exe"), installations);
        }

        // 2. Registry (most reliable on Windows)
        installations.addAll(detectFromRegistry());

        // 3. Common installation paths
        String[] commonPaths = {
            "C:\\Program Files\\Java",
            "C:\\Program Files (x86)\\Java",
            "C:\\Program Files\\Eclipse Adoptium",
            "C:\\Program Files\\Microsoft\\jdk",
            "C:\\Program Files\\Amazon Corretto",
            "C:\\Program Files\\RedHat\\java",
            "C:\\Program Files\\Azul Zulu",
            System.getenv("ProgramFiles") + "\\Java",
            System.getenv("ProgramFiles(x86)") + "\\Java"
        };

        for (String basePath : commonPaths) {
            if (basePath == null) continue;
            Path base = Paths.get(basePath);
            if (Files.exists(base)) {
                try (var stream = Files.list(base)) {
                    stream.filter(Files::isDirectory)
                        .forEach(dir -> {
                            checkJavaExe(dir.resolve("bin").resolve("javaw.exe"), installations);
                            checkJavaExe(dir.resolve("bin").resolve("java.exe"), installations);
                        });
                } catch (Exception ignored) {}
            }
        }

        // 4. where java
        try {
            Process p = Runtime.getRuntime().exec(new String[]{"where", "java"});
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                String line;
                while ((line = r.readLine()) != null) {
                    line = line.trim();
                    if (!line.isEmpty()) {
                        checkJavaExe(Paths.get(line), installations);
                    }
                }
            }
        } catch (Exception ignored) {}

        return installations;
    }

    private static List<JavaInstallation> detectFromRegistry() {
        List<JavaInstallation> installations = new ArrayList<>();
        try {
            Process p = Runtime.getRuntime().exec(new String[]{
                "reg", "query", "HKLM\\SOFTWARE\\JavaSoft\\JRE", "/s"
            });
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                String line;
                String currentVersion = null;
                String javaHome = null;
                while ((line = r.readLine()) != null) {
                    line = line.trim();
                    if (line.startsWith("HKEY_")) {
                        if (currentVersion != null && javaHome != null) {
                            checkJavaExe(Paths.get(javaHome, "bin", "javaw.exe"), installations);
                            checkJavaExe(Paths.get(javaHome, "bin", "java.exe"), installations);
                        }
                        currentVersion = null;
                        javaHome = null;
                    } else if (line.startsWith("JavaHome")) {
                        String[] parts = line.split("\\s+");
                        if (parts.length >= 3) {
                            javaHome = parts[2];
                        }
                    } else if (line.startsWith("CurrentVersion")) {
                        String[] parts = line.split("\\s+");
                        if (parts.length >= 3) {
                            currentVersion = parts[2];
                        }
                    }
                }
                if (currentVersion != null && javaHome != null) {
                    checkJavaExe(Paths.get(javaHome, "bin", "javaw.exe"), installations);
                    checkJavaExe(Paths.get(javaHome, "bin", "java.exe"), installations);
                }
            }
        } catch (Exception ignored) {}
        return installations;
    }

    private static void checkJavaExe(Path javaExe, List<JavaInstallation> installations) {
        if (Files.isRegularFile(javaExe)
                && (!System.getProperty("os.name", "").toLowerCase().contains("linux") || Files.isExecutable(javaExe))) {
            int version = getJavaVersion(javaExe.toString());
            if (version >= MIN_JAVA_VERSION) {
                String path = javaExe.toAbsolutePath().normalize().toString();
                if (installations.stream().noneMatch(inst -> inst.path().equals(path))) {
                    installations.add(new JavaInstallation(path, version));
                }
            }
        }
    }

    private static Optional<String> detectMac() {
        return detectAllMac().stream()
            .filter(inst -> inst.version >= MIN_JAVA_VERSION)
            .map(JavaInstallation::path)
            .findFirst();
    }

    private static List<JavaInstallation> detectAllMac() {
        List<JavaInstallation> installations = new ArrayList<>();

        String[] candidates = {
            "/usr/bin/java",
            "/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home/bin/java",
            "/Library/Java/JavaVirtualMachines/jdk-17.jdk/Contents/Home/bin/java",
            "/Library/Java/JavaVirtualMachines/jdk-11.jdk/Contents/Home/bin/java",
            "/opt/homebrew/opt/openjdk@21/bin/java",
            "/opt/homebrew/opt/openjdk@17/bin/java",
            "/usr/local/opt/openjdk@21/bin/java",
            "/usr/local/opt/openjdk@17/bin/java"
        };

        for (String path : candidates) {
            checkJavaExe(Paths.get(path), installations);
        }

        // /usr/libexec/java_home
        try {
            Process p = Runtime.getRuntime().exec(new String[]{"/usr/libexec/java_home", "-V"});
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getErrorStream()))) {
                String line;
                while ((line = r.readLine()) != null) {
                    if (line.contains(".jdk")) {
                        String[] parts = line.split("\\s+");
                        for (String part : parts) {
                            if (part.endsWith(".jdk")) {
                                Path javaExe = Paths.get(part, "Contents", "Home", "bin", "java");
                                checkJavaExe(javaExe, installations);
                            }
                        }
                    }
                }
            }
        } catch (Exception ignored) {}

        return installations;
    }

    private static Optional<String> detectLinux() {
        return detectAllLinux().stream()
            .filter(inst -> inst.version >= MIN_JAVA_VERSION)
            .map(JavaInstallation::path)
            .findFirst();
    }

    private static List<JavaInstallation> detectAllLinux() {
        List<JavaInstallation> installations = new ArrayList<>();

        String javaHome = System.getenv("JAVA_HOME");
        if (javaHome != null && !javaHome.isBlank()) {
            checkJavaExe(Paths.get(javaHome, "bin", "java"), installations);
        }

        String[] candidates = {
            "/usr/lib/jvm/java-25-openjdk/bin/java",
            "/usr/lib/jvm/java-21-openjdk/bin/java",
            "/usr/lib/jvm/java-17-openjdk/bin/java",
            "/usr/lib/jvm/java-11-openjdk/bin/java",
            "/usr/lib/jvm/default-java/bin/java",
            "/usr/bin/java",
            "/usr/lib/jvm/default/bin/java"
        };

        for (String path : candidates) {
            checkJavaExe(Paths.get(path), installations);
        }

        String userHome = System.getProperty("user.home", "");
        List<Path> javaHomeRoots = new ArrayList<>(List.of(
                Paths.get("/usr/lib/jvm"),
                Paths.get("/usr/java"),
                Paths.get("/opt/java")));
        if (!userHome.isBlank()) {
            javaHomeRoots.add(Paths.get(userHome, ".sdkman", "candidates", "java"));
            javaHomeRoots.add(Paths.get(userHome, ".jdks"));
            javaHomeRoots.add(Paths.get(userHome, ".asdf", "installs", "java"));
        }
        for (Path root : javaHomeRoots) {
            scanJavaHomes(root, installations);
        }

        String path = System.getenv("PATH");
        if (path != null) {
            for (String directory : path.split(java.util.regex.Pattern.quote(java.io.File.pathSeparator))) {
                if (!directory.isBlank()) {
                    checkJavaExe(Paths.get(directory).resolve("java"), installations);
                }
            }
        }

        // update-alternatives
        try {
            Process p = Runtime.getRuntime().exec(new String[]{"update-alternatives", "--list", "java"});
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                String line;
                while ((line = r.readLine()) != null) {
                    checkJavaExe(Paths.get(line.trim()), installations);
                }
            }
        } catch (Exception ignored) {}

        return installations;
    }

    private static int getJavaVersion(String javaExe) {
        try {
            Process p = Runtime.getRuntime().exec(new String[]{javaExe, "-version"});
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getErrorStream()))) {
                String line = r.readLine();
                if (line != null) {
                    return parseJavaVersionString(line);
                }
            }
        } catch (Exception ignored) {}
        return 0;
    }

    public static int parseJavaVersionString(String line) {
        Matcher m = VERSION_PATTERN.matcher(line);
        if (!m.find()) return 0;
        String version = m.group(1);
        if (version.isEmpty()) return 0;
        try {
            String[] tokens = version.split("\\.");
            if (tokens.length >= 2 && tokens[0].equals("1")) {
                return Integer.parseInt(tokens[1]);
            }
            return Integer.parseInt(tokens[0]);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static void clearCache() {
        detectionCache.clear();
    }

    public static record JavaInstallation(String path, int version) {}
}
