package de.neokit.launcher.service;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.neokit.launcher.utils.NeoKitLogger;
import de.neokit.launcher.utils.PlatformPaths;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermission;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.jar.Manifest;

public final class LauncherStatusService {
    private static final URI LATEST_COMMIT_URI =
            URI.create("https://api.github.com/repos/Leonard1606/Neokit/commits/main");
    private static final URI LATEST_RELEASE_URI =
            URI.create("https://api.github.com/repos/Leonard1606/Neokit/releases/latest");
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
            Optional<Path> xdgOpen = PlatformPaths.findExecutable("xdg-open");
            statuses.add(new DependencyStatus(
                    "xdg-utils",
                    xdgOpen.isPresent(),
                    xdgOpen.isPresent() ? "Available" : "Missing xdg-open"));
        }

        return List.copyOf(statuses);
    }

    public UpdateStatus checkForUpdates() throws IOException, InterruptedException {
        Instant buildTime = readBuildTime();
        try {
            HttpResponse<String> releaseResponse = send(LATEST_RELEASE_URI, "application/vnd.github+json");
            if (releaseResponse.statusCode() == 200) {
                JsonObject release = JsonParser.parseString(releaseResponse.body()).getAsJsonObject();
                String tag = release.has("tag_name") && !release.get("tag_name").isJsonNull()
                        ? release.get("tag_name").getAsString() : "";
                String publishedAt = release.has("published_at") && !release.get("published_at").isJsonNull()
                        ? release.get("published_at").getAsString() : null;
                Instant releaseTime = publishedAt == null ? null : Instant.parse(publishedAt);
                ReleaseAsset asset = findReleaseAsset(release);
                if (releaseTime != null) {
                    String buildVersion = readBuildVersion();
                    boolean comparableVersions = compareReleaseVersions(tag, buildVersion).isPresent();
                    return new UpdateStatus(
                            comparableVersions
                                    ? isNewerReleaseVersion(tag, buildVersion)
                                    : releaseTime.isAfter(buildTime),
                            "",
                            releaseTime,
                            buildTime,
                            REPOSITORY_URI,
                            tag,
                            asset == null ? "" : asset.name(),
                            asset == null ? "" : asset.downloadUrl(),
                            asset == null ? "" : asset.sha256Url());
                }
            }
        } catch (RuntimeException e) {
            NeoKitLogger.warning("GitHub release update check failed: " + e.getMessage());
        }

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
                REPOSITORY_URI,
                "",
                "",
                "",
                "");
    }

    static boolean isUpdateAvailable(Instant buildTime, Instant latestCommitTime) {
        return latestCommitTime.isAfter(buildTime);
    }

    static boolean isNewerReleaseVersion(String releaseTag, String buildVersion) {
        return compareReleaseVersions(releaseTag, buildVersion)
                .map(comparison -> comparison > 0)
                .orElse(false);
    }

    private static java.util.Optional<Integer> compareReleaseVersions(String releaseTag, String buildVersion) {
        String release = releaseTag == null ? "" : releaseTag.trim().replaceFirst("^[vV]", "");
        String current = buildVersion == null ? "" : buildVersion.trim().replaceFirst("^[vV]", "");
        if (!release.matches("\\d+(\\.\\d+)*") || !current.matches("\\d+(\\.\\d+)*")) {
            return java.util.Optional.empty();
        }

        try {
            String[] releaseParts = release.split("\\.");
            String[] currentParts = current.split("\\.");
            for (int i = 0; i < Math.max(releaseParts.length, currentParts.length); i++) {
                int releasePart = i < releaseParts.length ? Integer.parseInt(releaseParts[i]) : 0;
                int currentPart = i < currentParts.length ? Integer.parseInt(currentParts[i]) : 0;
                if (releasePart != currentPart) {
                    return java.util.Optional.of(Integer.compare(releasePart, currentPart));
                }
            }
            return java.util.Optional.of(0);
        } catch (NumberFormatException e) {
            return java.util.Optional.empty();
        }
    }

    public Path downloadUpdate(UpdateStatus update) throws IOException, InterruptedException {
        return downloadUpdate(update, InstallerCallbacks.NONE);
    }

    public Path downloadUpdate(UpdateStatus update, InstallerCallbacks callbacks)
            throws IOException, InterruptedException {
        if (update == null || update.assetUrl().isBlank()) {
            throw new IOException("This update does not provide a downloadable installer.");
        }

        callbacks.checkCancelled();
        callbacks.onStart("Connecting to GitHub...");
        HttpRequest request = HttpRequest.newBuilder(URI.create(update.assetUrl()))
                .timeout(Duration.ofMinutes(10))
                .header("Accept", "application/octet-stream")
                .header("User-Agent", "NeoKit-Launcher")
                .GET()
                .build();
        Path updateDirectory = PlatformPaths.getCacheDirectory("updates");
        Files.createDirectories(updateDirectory);
        String fileName = Path.of(update.assetName()).getFileName().toString();
        if (fileName.isBlank()) {
            throw new IOException("GitHub provided an invalid update package name.");
        }
        Path destination = updateDirectory.resolve(fileName);
        Path stagedFile = destination.resolveSibling(destination.getFileName() + ".part");
        boolean installed = false;
        try {
            HttpResponse<InputStream> download = HTTP_CLIENT.send(
                    request, HttpResponse.BodyHandlers.ofInputStream());
            try (InputStream input = download.body()) {
                if (download.statusCode() < 200 || download.statusCode() >= 300) {
                    throw new IOException("Update download returned HTTP " + download.statusCode() + ".");
                }
                long total = download.headers().firstValueAsLong("Content-Length").orElse(0);
                long received = 0;
                callbacks.onStart("Downloading " + update.assetName() + "...");
                try (OutputStream output = Files.newOutputStream(stagedFile,
                        StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
                    byte[] buffer = new byte[8192];
                    int count;
                    while ((count = input.read(buffer)) != -1) {
                        callbacks.checkCancelled();
                        output.write(buffer, 0, count);
                        received += count;
                        if (!callbacks.onProgress(received, total, "Downloading " + update.assetName() + "...")) {
                            callbacks.checkCancelled();
                            throw new CancellationException("Update download cancelled.");
                        }
                    }
                }
            }

            callbacks.checkCancelled();
            callbacks.onStart("Verifying update package...");
            verifySha256(stagedFile, update.sha256Url());
            callbacks.checkCancelled();
            makeExecutableOnLinux(stagedFile);
            Files.move(stagedFile, destination, StandardCopyOption.REPLACE_EXISTING);
            installed = true;
            return destination;
        } finally {
            if (!installed) {
                Files.deleteIfExists(stagedFile);
            }
        }
    }

    private static void makeExecutableOnLinux(Path file) {
        if (!PlatformPaths.isLinux()) {
            return;
        }
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        if (!name.endsWith(".appimage") && !name.endsWith(".run") && !name.endsWith(".sh")) {
            return;
        }
        try {
            Files.setPosixFilePermissions(file, Set.of(
                    PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE, PosixFilePermission.OWNER_EXECUTE,
                    PosixFilePermission.GROUP_READ, PosixFilePermission.GROUP_EXECUTE,
                    PosixFilePermission.OTHERS_READ, PosixFilePermission.OTHERS_EXECUTE));
        } catch (UnsupportedOperationException | IOException e) {
            NeoKitLogger.warning("Could not mark update as executable: " + e.getMessage());
        }
    }

    private void verifySha256(Path file, String sha256Url) throws IOException, InterruptedException {
        if (sha256Url == null || sha256Url.isBlank()) {
            return;
        }
        HttpResponse<String> response = send(URI.create(sha256Url), "text/plain");
        if (response.statusCode() != 200) {
            throw new IOException("Could not verify update checksum (HTTP " + response.statusCode() + ").");
        }
        String expected = response.body().trim().split("\\s+")[0].toLowerCase();
        if (!expected.matches("[0-9a-f]{64}")) {
            throw new IOException("The update checksum is invalid.");
        }
        String actual = sha256(file);
        if (!expected.equals(actual)) {
            throw new IOException("The downloaded update failed checksum verification.");
        }
    }

    private static String sha256(Path file) throws IOException {
        try (InputStream input = Files.newInputStream(file)) {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) != -1) {
                digest.update(buffer, 0, read);
            }
            StringBuilder result = new StringBuilder();
            for (byte value : digest.digest()) {
                result.append(String.format("%02x", value));
            }
            return result.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IOException("SHA-256 is not available.", e);
        }
    }

    private HttpResponse<String> send(URI uri, String accept) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(10))
                .header("Accept", accept)
                .header("User-Agent", "NeoKit-Launcher")
                .GET()
                .build();
        return HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static ReleaseAsset findReleaseAsset(JsonObject release) {
        return findReleaseAsset(release, System.getProperty("os.name", ""), getLinuxDistribution());
    }

    static ReleaseAsset findReleaseAsset(JsonObject release, String osName, String linuxDistribution) {
        if (!release.has("assets") || !release.get("assets").isJsonArray()) {
            return null;
        }
        for (String extension : preferredExtensions(osName, linuxDistribution)) {
            for (com.google.gson.JsonElement element : release.getAsJsonArray("assets")) {
                JsonObject asset = element.getAsJsonObject();
                String name = asset.has("name") ? asset.get("name").getAsString() : "";
                String downloadUrl = asset.has("browser_download_url")
                        ? asset.get("browser_download_url").getAsString() : "";
                if (name.isBlank() || downloadUrl.isBlank()) {
                    continue;
                }
                if (name.toLowerCase(Locale.ROOT).endsWith(extension)) {
                    return new ReleaseAsset(name, downloadUrl, findSiblingChecksum(release, name));
                }
            }
        }
        return null;
    }

    static List<String> preferredExtensions(String osName, String linuxDistribution) {
        String os = osName.toLowerCase(Locale.ROOT);
        if (os.contains("win")) {
            return List.of(".exe", ".msi", ".jar");
        }
        if (os.contains("mac")) {
            return List.of(".dmg", ".pkg", ".jar");
        }
        if (os.contains("linux")) {
            String distro = linuxDistribution == null ? "" : linuxDistribution.toLowerCase(Locale.ROOT);
            if (distro.contains("arch") || distro.contains("manjaro") || distro.contains("endeavouros")) {
                return List.of(".appimage", ".jar");
            }
            if (distro.contains("fedora") || distro.contains("rhel") || distro.contains("suse")
                    || distro.contains("centos") || distro.contains("rocky") || distro.contains("alma")) {
                return List.of(".rpm", ".appimage", ".jar");
            }
            if (distro.contains("debian") || distro.contains("ubuntu") || distro.contains("mint")
                    || distro.contains("pop") || distro.contains("kali")) {
                return List.of(".deb", ".appimage", ".jar");
            }
            return List.of(".appimage", ".deb", ".rpm", ".jar");
        }
        return List.of(".jar");
    }

    public static String getLinuxDistribution() {
        Path osRelease = Path.of("/etc/os-release");
        if (!Files.isReadable(osRelease)) {
            return "";
        }
        try {
            StringBuilder result = new StringBuilder();
            for (String line : Files.readAllLines(osRelease, StandardCharsets.UTF_8)) {
                if (line.startsWith("ID=") || line.startsWith("ID_LIKE=")) {
                    result.append(line.substring(line.indexOf('=') + 1)
                            .replace("\"", "").trim()).append(' ');
                }
            }
            return result.toString().trim();
        } catch (IOException e) {
            NeoKitLogger.warning("Could not read /etc/os-release: " + e.getMessage());
            return "";
        }
    }

    private static String findSiblingChecksum(JsonObject release, String assetName) {
        if (!release.has("assets") || !release.get("assets").isJsonArray()) {
            return "";
        }
        String checksumName = assetName + ".sha256";
        for (com.google.gson.JsonElement element : release.getAsJsonArray("assets")) {
            JsonObject asset = element.getAsJsonObject();
            if (!asset.has("name") || !asset.has("browser_download_url")) {
                continue;
            }
            if (asset.get("name").getAsString().equalsIgnoreCase(checksumName)) {
                return asset.get("browser_download_url").getAsString();
            }
        }
        return "";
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

    private static String readBuildVersion() throws IOException {
        try (InputStream manifestStream = LauncherStatusService.class.getResourceAsStream("/META-INF/MANIFEST.MF")) {
            if (manifestStream == null) {
                throw new IOException("Launcher build metadata is missing.");
            }
            String version = new Manifest(manifestStream).getMainAttributes().getValue("Launcher-Version");
            if (version == null || version.isBlank()) {
                throw new IOException("Launcher version metadata is missing.");
            }
            return version;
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

    private static boolean isLinux() {
        return System.getProperty("os.name", "").toLowerCase().contains("linux");
    }

    public record DependencyStatus(String name, boolean available, String detail) {}

    public record UpdateStatus(
            boolean updateAvailable,
            String latestCommit,
            Instant latestCommitTime,
            Instant buildTime,
            URI repositoryUrl,
            String releaseTag,
            String assetName,
            String assetUrl,
            String sha256Url) {}

    record ReleaseAsset(String name, String downloadUrl, String sha256Url) {}
}
