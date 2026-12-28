package de.neokit.launcher.service;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.jar.Manifest;

public final class LauncherStatusService {
    private static final URI LATEST_COMMIT_URI =
            URI.create("https://api.github.com/repos/Leonard1606/Neokit/commits/main");
    private static final URI REPOSITORY_URI = URI.create("https://github.com/Leonard1606/Neokit");
    private static final int REQUIRED_JAVA_VERSION = 25;

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    public List<DependencyStatus> checkDependencies() {
        List<DependencyStatus> statuses = new ArrayList<>();
        int javaVersion = Runtime.version().feature();
        statuses.add(new DependencyStatus(
                "Java runtime",
                javaVersion >= REQUIRED_JAVA_VERSION,
                "Detected Java " + javaVersion + "; NeoKit requires Java " + REQUIRED_JAVA_VERSION + "+."));

        if (isLinux()) {
            addLibraryStatus(statuses, "XRandR", "libXrandr.so.2");
            addLibraryStatus(statuses, "Xinerama", "libXinerama.so.1");
            addLibraryStatus(statuses, "Fontconfig", "libfontconfig.so.1");
            addLibraryStatus(statuses, "ALSA", "libasound.so.2");
            Optional<Path> xdgOpen = findExecutable("xdg-open");
            statuses.add(new DependencyStatus(
                    "xdg-utils",
                    xdgOpen.isPresent(),
                    xdgOpen.isPresent() ? "Available" : "Missing xdg-open"));
        }

        return List.copyOf(statuses);
    }

    public UpdateStatus checkForUpdates() throws IOException, InterruptedException {
        Instant buildTime = readBuildTime();
        HttpRequest request = HttpRequest.newBuilder(LATEST_COMMIT_URI)
                .timeout(Duration.ofSeconds(8))
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "NeoKit-Launcher")
                .GET()
                .build();

        HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("GitHub returned HTTP " + response.statusCode());
        }

        JsonObject commit = JsonParser.parseString(response.body()).getAsJsonObject();
        String sha = commit.get("sha").getAsString();
        if (!sha.matches("[0-9a-f]{40}")) {
            throw new IOException("GitHub returned an invalid commit ID.");
        }
        String commitDate = commit.getAsJsonObject("commit")
                .getAsJsonObject("committer")
                .get("date")
                .getAsString();
        Instant latestCommitTime = Instant.parse(commitDate);

        return new UpdateStatus(
                isUpdateAvailable(buildTime, latestCommitTime),
                sha,
                latestCommitTime,
                buildTime,
                REPOSITORY_URI);
    }

    static boolean isUpdateAvailable(Instant buildTime, Instant latestCommitTime) {
        return latestCommitTime.isAfter(buildTime);
    }

    private static Instant readBuildTime() throws IOException {
        try (InputStream manifestStream = LauncherStatusService.class.getResourceAsStream("/META-INF/MANIFEST.MF")) {
            if (manifestStream == null) {
                throw new IOException("Launcher build metadata is missing.");
            }
            String buildTime = new Manifest(manifestStream).getMainAttributes().getValue("Launcher-Build-Time");
            if (buildTime == null || buildTime.isBlank()) {
                throw new IOException("Launcher build timestamp is missing.");
            }
            try {
                return Instant.parse(buildTime);
            } catch (RuntimeException e) {
                throw new IOException("Launcher build timestamp is invalid.", e);
            }
        }
    }

    private static void addLibraryStatus(List<DependencyStatus> statuses, String name, String library) {
        Optional<Path> path = findLibrary(library);
        statuses.add(new DependencyStatus(
                name,
                path.isPresent(),
                path.isPresent() ? "Available" : "Missing " + library));
    }

    private static Optional<Path> findLibrary(String library) {
        for (Path directory : linuxLibraryDirectories()) {
            Path candidate = directory.resolve(library);
            if (Files.exists(candidate)) {
                return Optional.of(candidate);
            }
        }
        return Optional.empty();
    }

    private static List<Path> linuxLibraryDirectories() {
        List<Path> directories = new ArrayList<>(List.of(
                Path.of("/lib"), Path.of("/lib64"), Path.of("/usr/lib"), Path.of("/usr/lib64")));
        String architecture = switch (System.getProperty("os.arch", "").toLowerCase()) {
            case "amd64", "x86_64" -> "x86_64";
            case "aarch64", "arm64" -> "aarch64";
            case "i386", "i486", "i586", "i686", "x86" -> "i386";
            default -> null;
        };
        if (architecture != null) {
            directories.add(Path.of("/lib", architecture + "-linux-gnu"));
            directories.add(Path.of("/usr/lib", architecture + "-linux-gnu"));
        }
        return directories;
    }

    private static Optional<Path> findExecutable(String executable) {
        String path = System.getenv("PATH");
        if (path == null || path.isBlank()) {
            return Optional.empty();
        }
        for (String directory : path.split(java.util.regex.Pattern.quote(System.getProperty("path.separator")))) {
            if (!directory.isBlank()) {
                Path candidate = Path.of(directory).resolve(executable);
                if (Files.isRegularFile(candidate) && Files.isExecutable(candidate)) {
                    return Optional.of(candidate);
                }
            }
        }
        return Optional.empty();
    }

    private static boolean isLinux() {
        return System.getProperty("os.name", "").toLowerCase().contains("linux");
    }

    public record DependencyStatus(String name, boolean available, String detail) {}

    public record UpdateStatus(
            boolean updateAvailable,
            String latestCommit,
            Instant latestCommitTime,
            Instant buildTime,
            URI repositoryUrl) {}
}
