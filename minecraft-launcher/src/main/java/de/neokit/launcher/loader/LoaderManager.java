package de.neokit.launcher.loader;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.neokit.launcher.framework.ServiceRegistry;
import de.neokit.launcher.service.InstallerCallbacks;
import de.neokit.launcher.service.VersionFileService;
import de.neokit.launcher.utils.DownloadUtils;
import de.neokit.launcher.utils.NeoKitLogger;
import de.neokit.launcher.version_manager.Version;
import de.neokit.launcher.version_manager.VersionManager;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletionException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class LoaderManager {

    private static final String FABRIC_META = "https://meta.fabricmc.net/v2";
    private static final String QUILT_META = "https://meta.quiltmc.org/v3";
    private static final String FORGE_MAVEN = "https://maven.minecraftforge.net/";
    private static final String FABRIC_MAVEN = "https://maven.fabricmc.net/";
    private static final String QUILT_MAVEN = "https://maven.quiltmc.org/repository/release/";
    private static final String USER_AGENT = "NeoKitLauncher/1.0.0";

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private LoaderManager() {
    }

    public static List<InstalledLoader> getInstalledLoaders() {
        return LoaderRegistry.getInstalledLoaders();
    }

    public static InstalledLoader findInstalled(String loaderName, String mcVersion) {
        return LoaderRegistry.find(loaderName, mcVersion);
    }

    public static boolean isInstalled(String loaderName, String mcVersion) {
        InstalledLoader l = LoaderRegistry.find(loaderName, mcVersion);
        return l != null && isValid(l);
    }

    public static Set<String> getSupportedMinecraftVersions(String loaderName) throws IOException {
        LoaderType type = LoaderType.fromId(loaderName);
        if (type == null) {
            throw new IllegalArgumentException("Unsupported loader: " + loaderName);
        }

        String metadataUrl = switch (type) {
            case FABRIC -> FABRIC_META + "/versions/game";
            case QUILT -> QUILT_META + "/versions/game";
            case FORGE -> FORGE_MAVEN + "net/minecraftforge/forge/maven-metadata.xml";
        };
        String body = httpGetCached(metadataUrl, InstallerCallbacks.NONE);
        return parseSupportedMinecraftVersions(type, body);
    }

    static Set<String> parseSupportedMinecraftVersions(LoaderType type, String body) throws IOException {
        Set<String> versions = new HashSet<>();
        if (type == LoaderType.FABRIC || type == LoaderType.QUILT) {
            try {
                JsonArray entries = parseArray(body);
                for (JsonElement entry : entries) {
                    if (entry.isJsonObject() && entry.getAsJsonObject().has("version")) {
                        versions.add(entry.getAsJsonObject().get("version").getAsString());
                    }
                }
            } catch (RuntimeException e) {
                throw new IOException("Invalid " + type.getDisplayName() + " game-version metadata", e);
            }
        } else if (type == LoaderType.FORGE) {
            Matcher matcher = Pattern.compile("<version>([^<]+)</version>").matcher(body);
            Pattern gameVersionPattern = Pattern.compile(
                    "^(\\d+(?:\\.\\d+)+(?:-(?:pre|rc)\\d+)?)-.+$");
            while (matcher.find()) {
                String loaderVersion = matcher.group(1).trim();
                Matcher gameVersion = gameVersionPattern.matcher(loaderVersion);
                if (gameVersion.matches()) {
                    versions.add(gameVersion.group(1));
                }
            }
        } else {
            throw new IllegalArgumentException("Unsupported loader: " + type);
        }

        if (versions.isEmpty()) {
            throw new IOException("No supported Minecraft versions found for " + type.getDisplayName());
        }
        return Set.copyOf(versions);
    }

    public static boolean isValid(InstalledLoader loader) {
        if (loader == null || loader.getPath() == null) return false;
        Path root = loader.toPath();
        Path libsRoot = root.resolve(loader.getMcVersion()).resolve("libraries");
        Path profilePath = root.resolve(loader.getMcVersion()).resolve("profile.json");
        if (!Files.isDirectory(libsRoot)) return false;
        if (!Files.exists(profilePath)) return false;
        try (var stream = Files.walk(libsRoot, 8)) {
            return stream.anyMatch(p -> p.getFileName().toString().endsWith(".jar"));
        } catch (IOException e) {
            return false;
        }
    }

    public static void uninstallLoader(String loaderName, String mcVersion) {
        InstalledLoader l = LoaderRegistry.find(loaderName, mcVersion);
        if (l != null && l.getPath() != null) {
            try {
                Path root = l.toPath();
                deleteRecursively(root.resolve(mcVersion));
            } catch (Exception e) {
                NeoKitLogger.warning("Failed to delete loader files: " + e.getMessage());
            }
        }
        LoaderRegistry.unregister(loaderName, mcVersion);
    }

    public static InstalledLoader ensureInstalled(String loaderName, String mcVersion, Path mcDir) throws Exception {
        return ensureInstalled(loaderName, mcVersion, mcDir, InstallerCallbacks.NONE);
    }

    public static InstalledLoader ensureInstalled(String loaderName, String mcVersion, Path mcDir,
                                                  InstallerCallbacks callbacks) throws Exception {
        callbacks = callbacks != null ? callbacks : InstallerCallbacks.NONE;
        callbacks.checkCancelled();
        InstalledLoader existing = LoaderRegistry.find(loaderName, mcVersion);
        if (existing != null && isValid(existing)) {
            return existing;
        }
        if (existing != null) {
            NeoKitLogger.info("Loader " + loaderName + " for " + mcVersion + " is corrupted, reinstalling...");
        }
        return installLoader(loaderName, mcVersion, mcDir, callbacks);
    }

    public static InstalledLoader reinstallLoader(String loaderName, String mcVersion, Path mcDir) throws Exception {
        uninstallLoader(loaderName, mcVersion);
        return installLoader(loaderName, mcVersion, mcDir);
    }

    public static InstalledLoader installLoader(String loaderName, String mcVersion, Path mcDir) throws Exception {
        return installLoader(loaderName, mcVersion, mcDir, InstallerCallbacks.NONE);
    }

    public static InstalledLoader installLoader(String loaderName, String mcVersion, Path mcDir,
                                                InstallerCallbacks callbacks) throws Exception {
        callbacks = callbacks != null ? callbacks : InstallerCallbacks.NONE;
        callbacks.checkCancelled();
        LoaderType type = LoaderType.fromId(loaderName);
        if (type == null) {
            throw new IllegalStateException("Unsupported loader: " + loaderName);
        }
        callbacks.onStart("Checking " + type.getDisplayName() + " availability...");

        String loaderVersion;
        String mainClass;
        JsonObject profile;

        switch (type) {
            case FABRIC -> {
                loaderVersion = latestFabricLoaderVersion(mcVersion, callbacks);
                callbacks.checkCancelled();
                profile = fetchProfileJson(FABRIC_META + "/versions/loader/" + mcVersion + "/" + loaderVersion + "/profile/json", callbacks);
                mainClass = profileMainClass(profile, "net.fabricmc.loader.impl.launch.knot.KnotClient");
                downloadProfileLibraries(FABRIC_MAVEN, profile, loaderName, loaderVersion, mcVersion, callbacks);
            }
            case QUILT -> {
                loaderVersion = latestQuiltLoaderVersion(mcVersion, callbacks);
                callbacks.checkCancelled();
                profile = fetchProfileJson(QUILT_META + "/versions/loader/" + mcVersion + "/" + loaderVersion + "/profile/json", callbacks);
                mainClass = profileMainClass(profile, "org.quiltmc.loader.impl.launch.knot.KnotClient");
                downloadProfileLibraries(QUILT_MAVEN, profile, loaderName, loaderVersion, mcVersion, callbacks);
            }
            case FORGE -> {
                loaderVersion = latestForgeVersion(mcVersion, callbacks);
                Path installer = downloadForgeInstaller(mcVersion, loaderVersion, callbacks);
                profile = extractVersionJsonFromInstaller(installer);
                mainClass = profileMainClass(profile, "cpw.mods.modlauncher.Launcher");
                downloadForgeLibraries(profile, loaderVersion, mcVersion, callbacks);
            }
            default -> throw new IllegalStateException("Unsupported loader: " + loaderName);
        }

        callbacks.checkCancelled();
        callbacks.onStart("Saving " + type.getDisplayName() + " profile...");
        saveProfile(loaderName, loaderVersion, mcVersion, profile);

        InstalledLoader installed = new InstalledLoader(loaderName, loaderVersion, mcVersion,
                loaderRoot(loaderName, loaderVersion).toAbsolutePath().normalize().toString(), mainClass);
        LoaderRegistry.register(installed);
        NeoKitLogger.info("Installed loader " + loaderName + " " + loaderVersion + " for Minecraft " + mcVersion);
        return installed;
    }

    private static Path loaderRoot(String loaderName, String loaderVersion) {
        return LoaderRegistry.getLoadersDir().resolve(loaderName).resolve(loaderVersion);
    }

    private static void saveProfile(String loaderName, String loaderVersion, String mcVersion, JsonObject profile)
            throws IOException {
        Path target = loaderRoot(loaderName, loaderVersion).resolve(mcVersion).resolve("profile.json");
        Files.createDirectories(target.getParent());
        Files.writeString(target, GSON.toJson(profile));
    }

    public static Path getInstalledProfilePath(String loaderName, String loaderVersion, String mcVersion) {
        return loaderRoot(loaderName, loaderVersion).resolve(mcVersion).resolve("profile.json");
    }

    public static Path getInstalledLibrariesDir(String loaderName, String loaderVersion, String mcVersion) {
        return loaderRoot(loaderName, loaderVersion).resolve(mcVersion).resolve("libraries");
    }

    private static String profileMainClass(JsonObject profile, String fallback) {
        if (profile != null && profile.has("mainClass")) {
            return profile.get("mainClass").getAsString();
        }
        return fallback;
    }

    private static String latestFabricLoaderVersion(String mcVersion, InstallerCallbacks callbacks) throws IOException {
        JsonArray arr = parseArray(httpGetCached(FABRIC_META + "/versions/loader/" + mcVersion, callbacks));
        return latestLoaderFromEntries(arr);
    }

    private static String latestQuiltLoaderVersion(String mcVersion, InstallerCallbacks callbacks) throws IOException {
        JsonArray arr = parseArray(httpGetCached(QUILT_META + "/versions/loader/" + mcVersion, callbacks));
        String fallback = null;
        for (JsonElement el : arr) {
            callbacks.checkCancelled();
            if (!el.isJsonObject()) continue;
            JsonObject o = el.getAsJsonObject();
            if (!o.has("loader") || !o.getAsJsonObject("loader").has("version")) continue;
            JsonObject loader = o.getAsJsonObject("loader");
            String version = loader.get("version").getAsString();
            if (fallback == null) fallback = version;
            if (loader.has("stable") && loader.get("stable").getAsBoolean()) return version;
        }
        if (fallback != null) return fallback;
        throw new IOException("No Quilt loader available for " + mcVersion);
    }

    private static String latestLoaderFromEntries(JsonArray arr) throws IOException {
        String fallback = null;
        for (JsonElement el : arr) {
            if (!el.isJsonObject()) continue;
            JsonObject o = el.getAsJsonObject();
            if (!o.has("loader") || !o.getAsJsonObject("loader").has("version")) continue;
            JsonObject loader = o.getAsJsonObject("loader");
            String version = loader.get("version").getAsString();
            if (fallback == null) fallback = version;
            if (loader.has("stable") && loader.get("stable").getAsBoolean()) return version;
        }
        if (fallback != null) return fallback;
        throw new IOException("No Fabric loader available for this version");
    }

    private static String latestForgeVersion(String mcVersion, InstallerCallbacks callbacks) throws IOException {
        String body = httpGetCached(FORGE_MAVEN + "net/minecraftforge/forge/maven-metadata.xml", callbacks);
        List<String> versions = new ArrayList<>();
        Matcher m = Pattern.compile("<version>([^<]+)</version>").matcher(body);
        String prefix = mcVersion + "-";
        while (m.find()) {
            callbacks.checkCancelled();
            String v = m.group(1);
            if (v.startsWith(prefix)) versions.add(v);
        }
        if (versions.isEmpty()) {
            throw new IllegalStateException("No Forge versions available for Minecraft " + mcVersion);
        }
        versions.sort((a, b) -> {
            String pa = a.substring(prefix.length());
            String pb = b.substring(prefix.length());
            try {
                return Integer.compare(Integer.parseInt(pb), Integer.parseInt(pa));
            } catch (NumberFormatException e) {
                return pb.compareTo(pa);
            }
        });
        return versions.get(0);
    }

    private static Path downloadForgeInstaller(String mcVersion, String loaderVersion,
                                               InstallerCallbacks callbacks) throws IOException {
        callbacks.checkCancelled();
        Path dir = loaderRoot("forge", loaderVersion);
        Path target = dir.resolve("forge-" + loaderVersion + "-installer.jar");
        if (Files.exists(target) && Files.size(target) > 1000) return target;
        String url = FORGE_MAVEN + "net/minecraftforge/forge/" + loaderVersion + "/forge-" + loaderVersion + "-installer.jar";
        NeoKitLogger.info("Downloading Forge installer: " + url);
        Files.createDirectories(dir);
        callbacks.onStart("Downloading Forge installer...");
        Path downloaded = DownloadUtils.downloadFile(url, target,
                (done, total) -> callbacks.onProgress(done, total, "Downloading Forge installer..."), null)
                .join();
        callbacks.checkCancelled();
        if (downloaded == null) throw new IOException("Forge installer download was cancelled.");
        return target;
    }

    private static JsonObject extractVersionJsonFromInstaller(Path installerJar) throws IOException {
        try (ZipFile zip = new ZipFile(installerJar.toFile())) {
            ZipEntry entry = zip.getEntry("version.json");
            if (entry != null) {
                return parseZipEntryJson(zip, entry);
            }
            ZipEntry profileEntry = zip.getEntry("install_profile.json");
            if (profileEntry != null) {
                JsonObject profile = parseZipEntryJson(zip, profileEntry);
                if (profile.has("versionInfo") && profile.get("versionInfo").isJsonObject()) {
                    return profile.getAsJsonObject("versionInfo");
                }
            }
            throw new IllegalStateException("Forge installer has no version.json or install_profile.json: " + installerJar);
        }
    }

    private static JsonObject parseZipEntryJson(ZipFile zip, ZipEntry entry) throws IOException {
        try (var is = zip.getInputStream(entry)) {
            String json = new String(is.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            return JsonParser.parseString(json).getAsJsonObject();
        }
    }

    private static void downloadForgeLibraries(JsonObject profile, String loaderVersion, String mcVersion,
                                               InstallerCallbacks callbacks) throws IOException {
        JsonArray libraries = profile.has("libraries") ? profile.getAsJsonArray("libraries") : null;
        if (libraries == null) return;
        Path libsRoot = getInstalledLibrariesDir("forge", loaderVersion, mcVersion);
        Path installer = downloadForgeInstaller(mcVersion, loaderVersion, callbacks);
        callbacks.checkCancelled();
        extractForgeUniversalJar(installer, libsRoot, loaderVersion, callbacks);
        int count = downloadLibraries(FORGE_MAVEN, List.of("https://libraries.minecraft.net/"),
                libraries, libsRoot, true, callbacks);
        NeoKitLogger.info("Installed " + count + " Forge libraries for Minecraft " + mcVersion);
    }

    private static void extractForgeUniversalJar(Path installerJar, Path libsRoot, String loaderVersion,
                                                 InstallerCallbacks callbacks) throws IOException {
        callbacks.checkCancelled();
        String entryName = "forge-" + loaderVersion + "-universal.jar";
        Path target = libsRoot.resolve("net/minecraftforge/forge").resolve(loaderVersion).resolve(entryName);
        if (Files.exists(target)) return;
        try (ZipFile zip = new ZipFile(installerJar.toFile())) {
            ZipEntry entry = zip.getEntry(entryName);
            if (entry == null) return;
            Files.createDirectories(target.getParent());
            Path staged = target.resolveSibling(target.getFileName() + ".part");
            boolean committed = false;
            try {
                try (var is = zip.getInputStream(entry);
                     var out = Files.newOutputStream(staged)) {
                    byte[] buffer = new byte[8192];
                    int read;
                    while ((read = is.read(buffer)) != -1) {
                        callbacks.checkCancelled();
                        out.write(buffer, 0, read);
                    }
                }
                callbacks.checkCancelled();
                Files.move(staged, target, StandardCopyOption.REPLACE_EXISTING);
                committed = true;
            } finally {
                if (!committed) Files.deleteIfExists(staged);
            }
            NeoKitLogger.info("Extracted Forge universal jar: " + target);
        }
    }

    private static void downloadProfileLibraries(String mavenBase, JsonObject profile, String loaderName,
                                                 String loaderVersion, String mcVersion,
                                                 InstallerCallbacks callbacks) throws IOException {
        JsonArray libraries = profile.has("libraries") ? profile.getAsJsonArray("libraries") : null;
        if (libraries == null) return;
        Path libsRoot = getInstalledLibrariesDir(loaderName, loaderVersion, mcVersion);
        int count = downloadLibraries(mavenBase, List.of(), libraries, libsRoot, false, callbacks);
        NeoKitLogger.info("Installed " + count + " " + loaderName + " libraries for Minecraft " + mcVersion);
    }

    private static int downloadLibraries(String defaultBase, List<String> fallbackBases, JsonArray libraries,
                                         Path libsRoot, boolean clientOnly,
                                         InstallerCallbacks callbacks) throws IOException {
        int count = 0;
        for (JsonElement el : libraries) {
            callbacks.checkCancelled();
            if (!el.isJsonObject()) continue;
            JsonObject lib = el.getAsJsonObject();
            if (lib.has("rules") && !evaluateRules(lib.getAsJsonArray("rules"))) continue;
            if (lib.has("natives")) continue;
            if (clientOnly && lib.has("clientreq") && !lib.get("clientreq").getAsBoolean()) continue;
            if (!lib.has("name")) continue;
            String name = lib.get("name").getAsString();
            String[] parts = name.split(":");
            if (parts.length < 3) continue;

            String group = parts[0];
            String artifact = parts[1];
            String ver = parts[2];
            String classifier = parts.length > 3 ? parts[3] : "";
            String fileName = artifact + "-" + ver + (classifier.isEmpty() ? "" : "-" + classifier) + ".jar";
            Path target = libsRoot.resolve(group.replace('.', '/')).resolve(artifact).resolve(ver).resolve(fileName);

            if (Files.exists(target)) {
                count++;
                continue;
            }
            if (group.equals("net.minecraftforge") && artifact.equals("forge") && classifier.isEmpty()) {
                Path universal = libsRoot.resolve("net/minecraftforge/forge").resolve(ver).resolve("forge-" + ver + "-universal.jar");
                if (Files.exists(universal)) {
                    count++;
                    continue;
                }
            }

            String url = null;
            boolean fromBase = false;
            if (lib.has("downloads")) {
                JsonObject downloads = lib.getAsJsonObject("downloads");
                if (downloads.has("artifact")) {
                    JsonObject art = downloads.getAsJsonObject("artifact");
                    if (art.has("url")) url = art.get("url").getAsString();
                }
            }
            if (url == null || url.isEmpty()) {
                String base = lib.has("url") ? lib.get("url").getAsString() : defaultBase;
                url = base + group.replace('.', '/') + "/" + artifact + "/" + ver + "/" + fileName;
                fromBase = true;
            }

            try {
                Files.createDirectories(target.getParent());
                NeoKitLogger.info("Downloading loader library: " + name);
                downloadLoaderFile(url, target, name, callbacks);
                count++;
            } catch (Exception e) {
                if (callbacks.isCancelled()) callbacks.checkCancelled();
                boolean fallbackOk = false;
                if (fromBase && !fallbackBases.isEmpty()) {
                    for (String fallbackBase : fallbackBases) {
                        callbacks.checkCancelled();
                        String altUrl = fallbackBase + group.replace('.', '/') + "/" + artifact + "/" + ver + "/" + fileName;
                        try {
                            Files.deleteIfExists(target);
                            NeoKitLogger.info("Retrying loader library via " + fallbackBase + ": " + name);
                            downloadLoaderFile(altUrl, target, name, callbacks);
                            count++;
                            fallbackOk = true;
                            break;
                        } catch (Exception ex) {
                            if (callbacks.isCancelled()) callbacks.checkCancelled();
                            Files.deleteIfExists(target);
                        }
                    }
                }
                if (!fallbackOk) {
                    throw new IOException("Failed to download loader library " + name, e);
                }
            }
        }
        return count;
    }

    private static void downloadLoaderFile(String url, Path target, String name,
                                           InstallerCallbacks callbacks) throws IOException {
        callbacks.onStart("Downloading loader library " + name + "...");
        try {
            Path downloaded = DownloadUtils.downloadFile(url, target,
                    (done, total) -> callbacks.onProgress(done, total, "Downloading " + name + "..."), null)
                    .join();
            callbacks.checkCancelled();
            if (downloaded == null) {
                throw new IOException("Download returned no file for loader library " + name);
            }
        } catch (CompletionException e) {
            callbacks.checkCancelled();
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            throw new IOException("Failed to download loader library " + name + ": " + cause.getMessage(), cause);
        }
    }

    private static boolean evaluateRules(JsonArray rules) {
        String osName = System.getProperty("os.name").toLowerCase();
        String osArch = System.getProperty("os.arch").toLowerCase();
        boolean lastAction = false;
        for (JsonElement rule : rules) {
            JsonObject ruleObj = rule.getAsJsonObject();
            String action = ruleObj.get("action").getAsString();
            boolean matches = true;
            if (ruleObj.has("os")) {
                JsonObject os = ruleObj.getAsJsonObject("os");
                if (os.has("name")) {
                    String requiredOs = os.get("name").getAsString();
                    matches = switch (requiredOs) {
                        case "windows" -> osName.contains("win");
                        case "osx" -> osName.contains("mac");
                        case "linux" -> osName.contains("linux");
                        default -> false;
                    };
                }
                if (matches && os.has("arch")) {
                    matches = osArch.equals(os.get("arch").getAsString());
                }
            }
            if (ruleObj.has("features")) {
                matches = false;
            }
            lastAction = matches ? "allow".equals(action) : lastAction;
        }
        return lastAction;
    }

    private static JsonObject fetchProfileJson(String url, InstallerCallbacks callbacks) throws IOException {
        String body = httpGetCached(url, callbacks);
        JsonObject profile = JsonParser.parseString(body).getAsJsonObject();
        NeoKitLogger.info("Fetched loader profile from " + url);
        return profile;
    }

    private static JsonArray parseArray(String body) {
        return JsonParser.parseString(body).getAsJsonArray();
    }

    private static String httpGetCached(String url, InstallerCallbacks callbacks) throws IOException {
        String cached = LoaderRegistry.readCache(url);
        Exception lastException = null;
        for (int attempt = 1; attempt <= 3; attempt++) {
            callbacks.checkCancelled();
            callbacks.onStart("Contacting loader metadata service...");
            try {
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .header("User-Agent", USER_AGENT)
                        .header("Accept", "application/json, text/xml, */*")
                        .timeout(Duration.ofSeconds(20))
                        .GET()
                        .build();
                HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
                if (res.statusCode() == 200) {
                    LoaderRegistry.writeCache(url, res.body());
                    return res.body();
                }
                lastException = new IOException("HTTP " + res.statusCode() + ": " + url);
                NeoKitLogger.warning("Loader meta request returned HTTP " + res.statusCode() + ": " + url);
            } catch (Exception e) {
                if (callbacks.isCancelled()) callbacks.checkCancelled();
                if (e instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
                lastException = e;
                NeoKitLogger.warning("Loader meta request attempt " + attempt + "/3 failed (" + e.getMessage()
                        + "), using cached response if available");
            }
            if (attempt < 3) {
                try {
                    Thread.sleep(1000L * attempt);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new IOException("Loader meta request interrupted", ie);
                }
            }
        }
        callbacks.checkCancelled();
        if (cached != null) return cached;
        throw new IOException("Failed to fetch " + url + " (offline and no cache available)", lastException);
    }

    public static String prepareLoaderVersion(String mcVersion, String loaderName, Path mcDir) throws Exception {
        return prepareLoaderVersion(mcVersion, loaderName, mcDir, InstallerCallbacks.NONE);
    }

    public static String prepareLoaderVersion(String mcVersion, String loaderName, Path mcDir,
                                              InstallerCallbacks callbacks) throws Exception {
        callbacks = callbacks != null ? callbacks : InstallerCallbacks.NONE;
        callbacks.checkCancelled();
        InstalledLoader loader = ensureInstalled(loaderName, mcVersion, mcDir, callbacks);
        return generateLoaderVersionProfile(mcVersion, loaderName, loader, mcDir, callbacks);
    }

    private static String generateLoaderVersionProfile(String mcVersion, String loaderName, InstalledLoader loader,
                                                        Path mcDir, InstallerCallbacks callbacks) throws Exception {
        callbacks.checkCancelled();
        callbacks.onStart("Preparing " + loaderName + " version profile...");
        String loaderVersionId = mcVersion + "-" + loaderName;
        Path versionDir = mcDir.resolve("versions").resolve(loaderVersionId);
        Path versionJsonPath = versionDir.resolve(loaderVersionId + ".json");
        Path versionJarPath = versionDir.resolve(loaderVersionId + ".jar");

        if (Files.exists(versionJsonPath) && Files.exists(versionJarPath)) {
            callbacks.checkCancelled();
            if (!isLoaderVersionProfileValid(versionJsonPath, loader, mcVersion)) {
                NeoKitLogger.info("Loader version " + loaderVersionId + " is outdated, regenerating...");
                try { Files.deleteIfExists(versionJarPath); } catch (IOException ignored) {}
                try { Files.deleteIfExists(versionJsonPath); } catch (IOException ignored) {}
            } else {
                VersionManager.registerLoaderVersion(loaderVersionId, mcVersion, loaderName);
                return loaderVersionId;
            }
        }

        Path baseVersionDir = mcDir.resolve("versions").resolve(mcVersion);
        Path baseJsonPath = baseVersionDir.resolve(mcVersion + ".json");
        Path baseJarPath = baseVersionDir.resolve(mcVersion + ".jar");

        Version baseVersion = VersionManager.findVersion(mcVersion).orElse(null);
        if (baseVersion != null) {
            VersionManager.enrichFromManifest(baseVersion);
        }
        VersionFileService vfs = ServiceRegistry.getInstance().get(VersionFileService.class);
        Files.createDirectories(baseVersionDir);
        if (!Files.exists(baseJsonPath)) {
            callbacks.checkCancelled();
            if (baseVersion == null || baseVersion.getUrl() == null || baseVersion.getUrl().isEmpty()) {
                throw new IllegalStateException("No version JSON available for: " + mcVersion);
            }
            vfs.downloadVersionJson(baseVersion, baseVersionDir, baseJsonPath);
        }
        if (!Files.exists(baseJarPath)) {
            callbacks.checkCancelled();
            vfs.downloadClientJar(baseVersion, baseVersionDir, baseJarPath, baseJsonPath);
        }

        callbacks.checkCancelled();
        JsonObject baseJson = JsonParser.parseString(Files.readString(baseJsonPath)).getAsJsonObject();
        JsonObject merged = flattenBaseJson(baseJson, mcDir);
        merged.addProperty("id", loaderVersionId);
        merged.addProperty("mainClass", loader.getMainClass() != null ? loader.getMainClass() : "net.fabricmc.loader.impl.launch.knot.KnotClient");

        JsonObject profile = null;
        try {
            Path profilePath = getInstalledProfilePath(loaderName, loader.getVersion(), mcVersion);
            if (Files.exists(profilePath)) {
                profile = JsonParser.parseString(Files.readString(profilePath)).getAsJsonObject();
            }
        } catch (Exception e) {
            NeoKitLogger.warning("Failed to read loader profile: " + e.getMessage());
        }
        if (profile != null) {
            mergeLoaderJvmArgs(merged, profile);
        }
        ensureLegacyLaunchwrapperLibraries(merged);

        Files.createDirectories(versionDir);
        callbacks.checkCancelled();
        Files.writeString(versionJsonPath, GSON.toJson(merged));
        Files.copy(baseJarPath, versionJarPath, StandardCopyOption.REPLACE_EXISTING);

        callbacks.checkCancelled();
        VersionManager.registerLoaderVersion(loaderVersionId, mcVersion, loaderName);
        NeoKitLogger.info("Created loader version profile: " + loaderVersionId);
        return loaderVersionId;
    }

    private static void mergeLoaderJvmArgs(JsonObject merged, JsonObject profile) {
        JsonArray profileJvm = profile.has("arguments") && profile.getAsJsonObject("arguments").has("jvm")
                ? profile.getAsJsonObject("arguments").getAsJsonArray("jvm") : new JsonArray();

        JsonArray profileGame = profile.has("arguments") && profile.getAsJsonObject("arguments").has("game")
                ? profile.getAsJsonObject("arguments").getAsJsonArray("game") : new JsonArray();

        String profileGameArgs = null;
        if (profile.has("minecraftArguments")) {
            profileGameArgs = profile.get("minecraftArguments").getAsString();
        } else if (merged.has("minecraftArguments")) {
            profileGameArgs = merged.get("minecraftArguments").getAsString();
        }
        List<String> profileGameTokens = new ArrayList<>();
        if (profileGameArgs != null) {
            for (String token : profileGameArgs.split(" ")) {
                if (!token.isEmpty()) profileGameTokens.add(token);
            }
        }

        JsonObject args;
        if (merged.has("arguments") && merged.getAsJsonObject("arguments").isJsonObject()) {
            args = merged.getAsJsonObject("arguments");
            JsonArray jvm = args.has("jvm") ? args.getAsJsonArray("jvm") : new JsonArray();
            for (JsonElement el : profileJvm) {
                if (!containsElement(jvm, el)) jvm.add(el);
            }
            args.add("jvm", jvm);
            JsonArray game = args.has("game") ? args.getAsJsonArray("game") : new JsonArray();
            for (String token : profileGameTokens) {
                if (!containsString(game, token)) game.add(token);
            }
            for (JsonElement el : profileGame) {
                if (!containsElement(game, el)) game.add(el);
            }
            args.add("game", game);
        } else {
            args = new JsonObject();
            JsonArray game = new JsonArray();
            for (String token : profileGameTokens) game.add(token);
            for (JsonElement el : profileGame) game.add(el);
            JsonArray jvm = new JsonArray();
            for (JsonElement el : profileJvm) jvm.add(el);
            args.add("game", game);
            args.add("jvm", jvm);
            merged.add("arguments", args);
        }
        if (merged.has("minecraftArguments")) {
            merged.remove("minecraftArguments");
        }
    }

    private static boolean containsElement(JsonArray array, JsonElement element) {
        for (JsonElement el : array) {
            if (el.equals(element)) return true;
        }
        return false;
    }

    private static boolean containsString(JsonArray array, String value) {
        for (JsonElement el : array) {
            if (el.isJsonPrimitive() && el.getAsString().equals(value)) return true;
        }
        return false;
    }

    private static JsonObject flattenBaseJson(JsonObject versionJson, Path mcDir) throws IOException {
        if (!versionJson.has("inheritsFrom")) return versionJson;
        String parentId = versionJson.get("inheritsFrom").getAsString();
        Path parentJsonPath = mcDir.resolve("versions").resolve(parentId).resolve(parentId + ".json");
        if (!Files.exists(parentJsonPath)) {
            throw new IOException("Parent version JSON missing for inheritsFrom: " + parentId);
        }
        JsonObject parent = flattenBaseJson(JsonParser.parseString(Files.readString(parentJsonPath)).getAsJsonObject(), mcDir);
        JsonObject merged = parent.deepCopy();
        if (versionJson.has("libraries")) {
            JsonArray libs = merged.has("libraries") ? merged.getAsJsonArray("libraries") : new JsonArray();
            Set<String> names = new HashSet<>();
            for (JsonElement el : libs) {
                if (el.isJsonObject() && el.getAsJsonObject().has("name")) {
                    names.add(el.getAsJsonObject().get("name").getAsString());
                }
            }
            for (JsonElement el : versionJson.getAsJsonArray("libraries")) {
                if (el.isJsonObject() && el.getAsJsonObject().has("name")
                        && !names.contains(el.getAsJsonObject().get("name").getAsString())) {
                    libs.add(el);
                    names.add(el.getAsJsonObject().get("name").getAsString());
                }
            }
            merged.add("libraries", libs);
        }
        for (String key : List.of("downloads", "assetIndex", "arguments", "minecraftArguments")) {
            if (versionJson.has(key)) merged.add(key, versionJson.get(key));
        }
        if (versionJson.has("mainClass")) {
            merged.addProperty("mainClass", versionJson.get("mainClass").getAsString());
        }
        return merged;
    }

    private static void ensureLegacyLaunchwrapperLibraries(JsonObject merged) {
        if (!gameArgsString(merged).contains("--tweakClass")) return;
        JsonArray libs = merged.has("libraries") ? merged.getAsJsonArray("libraries") : new JsonArray();
        addLibraryIfMissing(libs, "net.minecraft:launchwrapper:1.12", "https://libraries.minecraft.net/");
        addLibraryIfMissing(libs, "org.ow2.asm:asm-debug-all:5.0.3", "https://repo1.maven.org/maven2/");
        merged.add("libraries", libs);
    }

    private static void addLibraryIfMissing(JsonArray libs, String name, String url) {
        for (JsonElement el : libs) {
            if (el.isJsonObject() && el.getAsJsonObject().has("name")
                    && el.getAsJsonObject().get("name").getAsString().equals(name)) {
                return;
            }
        }
        JsonObject lib = new JsonObject();
        lib.addProperty("name", name);
        lib.addProperty("url", url);
        libs.add(lib);
    }

    private static boolean isLoaderVersionProfileValid(Path versionJsonPath, InstalledLoader loader, String mcVersion) {
        try {
            JsonObject json = JsonParser.parseString(Files.readString(versionJsonPath)).getAsJsonObject();
            String expectedMainClass = loader.getMainClass() != null ? loader.getMainClass() : "net.fabricmc.loader.impl.launch.knot.KnotClient";
            String jsonMainClass = json.has("mainClass") ? json.get("mainClass").getAsString() : "";
            if (!expectedMainClass.equals(jsonMainClass)) return false;

            Path profilePath = getInstalledProfilePath(loader.getLoaderName(), loader.getVersion(), mcVersion);
            if (!Files.exists(profilePath)) return false;
            JsonObject profile = JsonParser.parseString(Files.readString(profilePath)).getAsJsonObject();

            String jsonGame = gameArgsString(json);

            String profileArgs = profile.has("minecraftArguments") ? profile.get("minecraftArguments").getAsString() : null;
            if (profileArgs != null && profileArgs.contains("--tweakClass")) {
                if (!jsonGame.contains("--tweakClass")) return false;
                if (!librariesContain(json, "launchwrapper")) return false;
                if (!librariesContain(json, "asm-debug-all") && !librariesContain(json, "asm-all")) return false;
                return true;
            }

            if (profile.has("arguments") && profile.getAsJsonObject("arguments").has("game")) {
                JsonArray profileGame = profile.getAsJsonObject("arguments").getAsJsonArray("game");
                for (int i = 0; i < profileGame.size(); i++) {
                    JsonElement el = profileGame.get(i);
                    if (!el.isJsonPrimitive()) continue;
                    String flag = el.getAsString();
                    if (flag.startsWith("--")) {
                        if (!jsonGame.contains(flag)) return false;
                        if (i + 1 < profileGame.size() && profileGame.get(i + 1).isJsonPrimitive()) {
                            String value = profileGame.get(i + 1).getAsString();
                            if (!value.startsWith("--") && !value.contains("${") && !value.startsWith("$")) {
                                if (!jsonGame.contains(value)) return false;
                            }
                        }
                    }
                }
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean librariesContain(JsonObject json, String artifact) {
        if (!json.has("libraries")) return false;
        for (JsonElement el : json.getAsJsonArray("libraries")) {
            if (el.isJsonObject() && el.getAsJsonObject().has("name")
                    && el.getAsJsonObject().get("name").getAsString().contains(artifact)) {
                return true;
            }
        }
        return false;
    }

    private static String gameArgsString(JsonObject json) {
        if (json.has("minecraftArguments")) {
            return json.get("minecraftArguments").getAsString();
        }
        if (json.has("arguments") && json.getAsJsonObject("arguments").has("game")) {
            StringBuilder sb = new StringBuilder();
            for (JsonElement el : json.getAsJsonObject("arguments").getAsJsonArray("game")) {
                if (el.isJsonPrimitive()) {
                    sb.append(el.getAsString()).append(" ");
                }
            }
            return sb.toString();
        }
        return "";
    }

    public static String getLoaderNameFromVersion(String versionId) {
        if (versionId == null) return null;
        String lower = versionId.toLowerCase();
        for (String loader : List.of("fabric", "quilt", "forge", "neoforge")) {
            if (lower.endsWith("-" + loader)) return loader;
        }
        return null;
    }

    public static String getBaseVersionFromLoaderVersion(String versionId) {
        String loader = getLoaderNameFromVersion(versionId);
        if (loader == null) return versionId;
        return versionId.substring(0, versionId.length() - loader.length() - 1);
    }

    public static boolean isLoaderVersion(String versionId, Path mcDir) {
        if (getLoaderNameFromVersion(versionId) != null) return true;
        Path json = mcDir.resolve("versions").resolve(versionId).resolve(versionId + ".json");
        if (Files.exists(json)) {
            try {
                JsonObject root = JsonParser.parseString(Files.readString(json)).getAsJsonObject();
                if (root.has("mainClass")) {
                    String mc = root.get("mainClass").getAsString().toLowerCase();
                    if (mc.contains("fabric") || mc.contains("quilt") || mc.contains("neoforge")
                            || mc.contains("modlauncher") || mc.contains("forge")) {
                        return true;
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return false;
    }

    public static void appendLoaderLibraries(List<String> classpath, String versionId, Path mcDir) {
        String loaderName = getLoaderNameFromVersion(versionId);
        if (loaderName == null) return;
        String mcVersion = getBaseVersionFromLoaderVersion(versionId);
        InstalledLoader loader = LoaderRegistry.find(loaderName, mcVersion);
        if (loader == null || loader.getPath() == null) return;
        Path libsRoot = Paths.get(loader.getPath()).resolve(mcVersion).resolve("libraries");
        if (!Files.isDirectory(libsRoot)) return;
        try (var stream = Files.walk(libsRoot, 8)) {
            stream.filter(p -> p.getFileName().toString().endsWith(".jar"))
                    .sorted()
                    .forEach(p -> classpath.add(p.toAbsolutePath().toString()));
        } catch (IOException e) {
            NeoKitLogger.warning("Failed to scan loader libraries: " + e.getMessage());
        }
    }

    private static void deleteRecursively(Path dir) throws IOException {
        if (!Files.exists(dir)) return;
        try (var stream = Files.walk(dir)) {
            stream.sorted(java.util.Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException ignored) {
                }
            });
        }
    }
}
