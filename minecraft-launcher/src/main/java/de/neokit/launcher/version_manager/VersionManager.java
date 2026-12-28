package de.neokit.launcher.version_manager;

import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import de.neokit.launcher.config.ConfigManager;
import de.neokit.launcher.utils.NeoKitLogger;
import de.neokit.launcher.utils.PlatformPaths;
import de.neokit.launcher.utils.ShutdownManager;

import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.time.ZonedDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class VersionManager {

    private static final String MANIFEST_URL = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";
    private static final HttpClient HTTP = ShutdownManager.getInstance().getHttpClient();
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(ZonedDateTime.class, new ZonedDateTimeTypeAdapter())
            .setPrettyPrinting()
            .create();

    private static final Path CUSTOM_VERSIONS_DIR = PlatformPaths.getDataDirectory("custom_versions");
    private static final Path CUSTOM_VERSIONS_FILE = CUSTOM_VERSIONS_DIR.resolve("versions.json");

    private static List<Version> cachedVersions = null;
    private static long cacheTime = 0;
    private static final long CACHE_DURATION = 5 * 60 * 1000;
    private static final Map<String, Version> versionMap = new ConcurrentHashMap<>();
    private static final List<Version> customVersions = new ArrayList<>();
    private static final List<Version> discoveredVersions = new java.util.concurrent.CopyOnWriteArrayList<>();

    static {
        loadCustomVersions();
    }

    public static CompletableFuture<List<Version>> loadVersionsAsync() {
        return CompletableFuture.supplyAsync(() -> {
            long now = System.currentTimeMillis();
            if (cachedVersions != null && (now - cacheTime) < CACHE_DURATION) {
                return mergeWithCustom(cachedVersions);
            }

            try {
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(MANIFEST_URL))
                        .timeout(java.time.Duration.ofSeconds(15))
                        .GET()
                        .build();

                HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString());

                if (res.statusCode() != 200) {
                    NeoKitLogger.warning("Failed to load version manifest: HTTP " + res.statusCode());
                    return mergeWithCustom(cachedVersions);
                }

                VersionManifest manifest = GSON.fromJson(res.body(), VersionManifest.class);
                if (manifest == null || manifest.getVersions() == null) {
                    return mergeWithCustom(cachedVersions);
                }

                List<Version> sorted = manifest.getVersions().stream()
                        .sorted((a, b) -> {
                            ZonedDateTime ta = a.getReleaseTime();
                            ZonedDateTime tb = b.getReleaseTime();
                            if (ta == null && tb == null) return 0;
                            if (ta == null) return 1;
                            if (tb == null) return -1;
                            return tb.compareTo(ta);
                        })
                        .collect(Collectors.toList());

                cachedVersions = sorted;
                cacheTime = now;

                versionMap.clear();
                for (Version v : sorted) {
                    versionMap.put(v.getId(), v);
                }

                NeoKitLogger.info("Loaded " + sorted.size() + " versions from manifest");
                return mergeWithCustom(sorted);

            } catch (Exception e) {
                NeoKitLogger.error("Failed to load version manifest", e);
                return mergeWithCustom(cachedVersions);
            }
        });
    }

    private static List<Version> mergeWithCustom(List<Version> mojangVersions) {
        if (discoveredVersions.isEmpty()) {
            scanVersionsDirectory();
        }
        List<Version> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Version cv : customVersions) {
            result.add(cv);
            seen.add(cv.getId());
        }
        for (Version dv : discoveredVersions) {
            if (seen.add(dv.getId())) {
                result.add(dv);
            }
        }
        if (mojangVersions != null) {
            for (Version mv : mojangVersions) {
                if (seen.add(mv.getId())) {
                    result.add(mv);
                }
            }
        }
        return result;
    }

    private static void scanVersionsDirectory() {
        Path mcDir = ConfigManager.getMinecraftDirectory() != null
                ? Paths.get(ConfigManager.getMinecraftDirectory()) : Paths.get("./minecraft");
        Path versionsDir = mcDir.resolve("versions");
        if (!Files.isDirectory(versionsDir)) return;

        discoveredVersions.clear();
        try (Stream<Path> dirs = Files.list(versionsDir)) {
            List<Path> versionDirs = dirs.filter(Files::isDirectory).collect(Collectors.toList());
            int found = 0;
            for (Path dir : versionDirs) {
                String id = dir.getFileName().toString();
                Path json = dir.resolve(id + ".json");
                Path jar = dir.resolve(id + ".jar");
                if (!Files.exists(json) && !Files.exists(jar)) continue;

                Version v = Version.createCustom(id, "Found in versions directory", "release");
                if (Files.exists(json)) v.setLocalJsonPath(json.toAbsolutePath().toString());
                if (Files.exists(jar)) v.setLocalJarPath(jar.toAbsolutePath().toString());
                discoveredVersions.add(v);
                found++;
            }
            NeoKitLogger.info("Discovered " + found + " versions in versions directory");
        } catch (Exception e) {
            NeoKitLogger.error("Failed to scan versions directory", e);
        }
    }

    public static Optional<Version> findVersion(String id) {
        if (discoveredVersions.isEmpty()) {
            scanVersionsDirectory();
        }
        for (Version cv : customVersions) {
            if (cv.getId().equals(id)) return Optional.of(cv);
        }
        for (Version dv : discoveredVersions) {
            if (dv.getId().equals(id)) return Optional.of(dv);
        }
        if (cachedVersions != null) {
            return Optional.ofNullable(versionMap.get(id));
        }
        return Optional.empty();
    }

    public static void enrichFromManifest(Version version) {
        if (version == null) return;
        boolean hasUrl = version.getUrl() != null && !version.getUrl().isEmpty();
        boolean hasSha1 = version.getSha1() != null && !version.getSha1().isEmpty();
        boolean hasSize = version.getSize() > 0;
        if (hasUrl && hasSha1 && hasSize) return;

        Version manifestVersion = versionMap.get(version.getId());
        if (manifestVersion == null && cachedVersions == null) {
            try {
                loadVersionsAsync().get(15, java.util.concurrent.TimeUnit.SECONDS);
            } catch (Exception ignored) {
            }
            manifestVersion = versionMap.get(version.getId());
        }
        if (manifestVersion == null) {
            NeoKitLogger.info("No manifest entry to repair attributes for: " + version.getId());
            return;
        }

        if (!hasUrl && manifestVersion.getUrl() != null && !manifestVersion.getUrl().isEmpty()) {
            version.setUrl(manifestVersion.getUrl());
        }
        if (!hasSha1 && manifestVersion.getSha1() != null && !manifestVersion.getSha1().isEmpty()) {
            version.setSha1(manifestVersion.getSha1());
        }
        if (!hasSize && manifestVersion.getSize() > 0) {
            version.setSize(manifestVersion.getSize());
        }
        if (version.getType() == Version.Type.UNKNOWN && manifestVersion.getTypeRaw() != null) {
            version.setType(manifestVersion.getTypeRaw());
        }
        if (version.getReleaseTime() == null && manifestVersion.getReleaseTime() != null) {
            version.setReleaseTime(manifestVersion.getReleaseTime());
        }
        NeoKitLogger.info("Repaired version attributes from manifest: " + version.getId());
    }

    public static List<Version> searchVersions(String query) {
        List<Version> all = mergeWithCustom(cachedVersions);
        if (query == null || query.trim().isEmpty()) {
            return all;
        }
        String lower = query.toLowerCase().trim();
        return all.stream()
                .filter(v -> v.getId().toLowerCase().contains(lower))
                .collect(Collectors.toList());
    }

    public static void clearCache() {
        cachedVersions = null;
        cacheTime = 0;
        versionMap.clear();
        discoveredVersions.clear();
    }

    public static boolean importCustomVersion(String name, String description, String jarPath, String jsonPath, String type) {
        try {
            Path versionDir = ConfigManager.getMinecraftDirectory() != null
                    ? Paths.get(ConfigManager.getMinecraftDirectory()).resolve("versions").resolve(name)
                    : Paths.get("./minecraft/versions").resolve(name);
            Files.createDirectories(versionDir);

            Path destJar = versionDir.resolve(name + ".jar");
            if (jarPath != null && !jarPath.isEmpty()) {
                Path srcJar = Paths.get(jarPath);
                if (Files.exists(srcJar)) {
                    Files.copy(srcJar, destJar, StandardCopyOption.REPLACE_EXISTING);
                }
            }

            Path destJson = versionDir.resolve(name + ".json");
            if (jsonPath != null && !jsonPath.isEmpty()) {
                Path srcJson = Paths.get(jsonPath);
                if (Files.exists(srcJson)) {
                    Files.copy(srcJson, destJson, StandardCopyOption.REPLACE_EXISTING);
                }
            }

            Version custom = Version.createCustom(name, description, type);
            custom.setLocalJarPath(destJar.toAbsolutePath().toString());
            if (Files.exists(destJson)) {
                custom.setLocalJsonPath(destJson.toAbsolutePath().toString());
            }

            customVersions.removeIf(v -> v.getId().equals(name));
            customVersions.add(custom);
            saveCustomVersions();

            NeoKitLogger.info("Imported custom version: " + name);
            return true;
        } catch (Exception e) {
            NeoKitLogger.error("Failed to import custom version: " + name, e);
            return false;
        }
    }

    public static boolean importFromDirectory(String name, String description, String sourceDir, String type) {
        try {
            Path srcDir = Paths.get(sourceDir);
            if (!Files.isDirectory(srcDir)) {
                NeoKitLogger.error("Source directory does not exist: " + sourceDir);
                return false;
            }

            Path versionDir = ConfigManager.getMinecraftDirectory() != null
                    ? Paths.get(ConfigManager.getMinecraftDirectory()).resolve("versions").resolve(name)
                    : Paths.get("./minecraft/versions").resolve(name);
            Files.createDirectories(versionDir);

            Path srcJar = srcDir.resolve(name + ".jar");
            Path destJar = versionDir.resolve(name + ".jar");
            if (Files.exists(srcJar)) {
                Files.copy(srcJar, destJar, StandardCopyOption.REPLACE_EXISTING);
            } else {
                Optional<Path> anyJar = Files.list(srcDir)
                        .filter(p -> p.toString().endsWith(".jar"))
                        .findFirst();
                if (anyJar.isPresent()) {
                    Files.copy(anyJar.get(), destJar, StandardCopyOption.REPLACE_EXISTING);
                }
            }

            Path srcJson = srcDir.resolve(name + ".json");
            Path destJson = versionDir.resolve(name + ".json");
            if (Files.exists(srcJson)) {
                Files.copy(srcJson, destJson, StandardCopyOption.REPLACE_EXISTING);
            } else {
                Optional<Path> anyJson = Files.list(srcDir)
                        .filter(p -> p.toString().endsWith(".json") && !p.getFileName().toString().equals("manifest.json"))
                        .findFirst();
                if (anyJson.isPresent()) {
                    Files.copy(anyJson.get(), destJson, StandardCopyOption.REPLACE_EXISTING);
                }
            }

            Version custom = Version.createCustom(name, description, type);
            if (Files.exists(destJar)) {
                custom.setLocalJarPath(destJar.toAbsolutePath().toString());
            }
            if (Files.exists(destJson)) {
                custom.setLocalJsonPath(destJson.toAbsolutePath().toString());
            }

            customVersions.removeIf(v -> v.getId().equals(name));
            customVersions.add(custom);
            saveCustomVersions();

            NeoKitLogger.info("Imported custom version from directory: " + name);
            return true;
        } catch (Exception e) {
            NeoKitLogger.error("Failed to import custom version from directory: " + name, e);
            return false;
        }
    }

    public static boolean removeCustomVersion(String id) {
        boolean removed = customVersions.removeIf(v -> v.getId().equals(id));
        if (removed) {
            saveCustomVersions();
            NeoKitLogger.info("Removed custom version: " + id);
        }
        return removed;
    }

    public static List<Version> getCustomVersions() {
        return new ArrayList<>(customVersions);
    }

    public static boolean isCustomVersion(String id) {
        return customVersions.stream().anyMatch(v -> v.getId().equals(id))
                || discoveredVersions.stream().anyMatch(v -> v.getId().equals(id));
    }

    public static void registerOptifineVersion(String optifineVersionId, String baseVersionId) {
        Path mcDir = ConfigManager.getMinecraftDirectory() != null
                ? Paths.get(ConfigManager.getMinecraftDirectory()) : Paths.get("./minecraft");
        Path versionDir = mcDir.resolve("versions").resolve(optifineVersionId);

        Version v = Version.createCustom(optifineVersionId, baseVersionId + " + OptiFine", "release");
        Path jarPath = versionDir.resolve(optifineVersionId + ".jar");
        Path jsonPath = versionDir.resolve(optifineVersionId + ".json");
        if (Files.exists(jarPath)) v.setLocalJarPath(jarPath.toAbsolutePath().toString());
        if (Files.exists(jsonPath)) v.setLocalJsonPath(jsonPath.toAbsolutePath().toString());

        boolean reRegistered = customVersions.stream().anyMatch(existing -> existing.getId().equals(optifineVersionId));
        customVersions.removeIf(existing -> existing.getId().equals(optifineVersionId));
        customVersions.add(v);

        // keep the discovery cache in sync so a stale scan never shadows the registered entry
        discoveredVersions.removeIf(d -> d.getId().equals(optifineVersionId));

        saveCustomVersions();
        NeoKitLogger.info((reRegistered ? "Re-registered" : "Registered") + " OptiFine version: " + optifineVersionId);
    }

    public static void registerFabricVersion(String fabricVersionId, String baseVersionId) {
        registerLoaderVersion(fabricVersionId, baseVersionId, "Fabric");
    }

    public static void registerLoaderVersion(String loaderVersionId, String baseVersionId, String loaderName) {
        Path mcDir = ConfigManager.getMinecraftDirectory() != null
                ? Paths.get(ConfigManager.getMinecraftDirectory()) : Paths.get("./minecraft");
        Path versionDir = mcDir.resolve("versions").resolve(loaderVersionId);

        Version v = Version.createCustom(loaderVersionId, baseVersionId + " + " + loaderName, "release");
        Path jarPath = versionDir.resolve(loaderVersionId + ".jar");
        Path jsonPath = versionDir.resolve(loaderVersionId + ".json");
        if (Files.exists(jarPath)) v.setLocalJarPath(jarPath.toAbsolutePath().toString());
        if (Files.exists(jsonPath)) v.setLocalJsonPath(jsonPath.toAbsolutePath().toString());

        customVersions.removeIf(existing -> existing.getId().equals(loaderVersionId));
        customVersions.add(v);
        saveCustomVersions();
        NeoKitLogger.info("Registered loader version: " + loaderVersionId);
    }

    private static void loadCustomVersions() {
        try {
            if (Files.exists(CUSTOM_VERSIONS_FILE)) {
                String json = Files.readString(CUSTOM_VERSIONS_FILE);
                List<Version> loaded = GSON.fromJson(json, new TypeToken<List<Version>>(){}.getType());
                if (loaded != null) {
                    customVersions.clear();
                    customVersions.addAll(loaded);
                    NeoKitLogger.info("Loaded " + loaded.size() + " custom versions");
                }
            }
        } catch (Exception e) {
            NeoKitLogger.error("Failed to load custom versions", e);
        }
    }

    private static void saveCustomVersions() {
        try {
            Files.createDirectories(CUSTOM_VERSIONS_DIR);
            String json = GSON.toJson(customVersions);
            Files.writeString(CUSTOM_VERSIONS_FILE, json);
        } catch (Exception e) {
            NeoKitLogger.error("Failed to save custom versions", e);
        }
    }

    public static List<LauncherProfile> readLauncherProfiles(Path filePath) {
        List<LauncherProfile> profiles = new ArrayList<>();
        try {
            String json = Files.readString(filePath);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            JsonObject profilesObj = root.has("profiles") ? root.getAsJsonObject("profiles") : null;
            if (profilesObj == null) return profiles;

            for (Map.Entry<String, JsonElement> entry : profilesObj.entrySet()) {
                JsonObject p = entry.getValue().getAsJsonObject();
                LauncherProfile lp = new LauncherProfile();
                lp.id = entry.getKey();
                lp.name = p.has("name") ? p.get("name").getAsString() : "Unnamed Profile";
                lp.lastVersionId = p.has("lastVersionId") ? p.get("lastVersionId").getAsString() : "";
                lp.javaArgs = p.has("javaArgs") ? p.get("javaArgs").getAsString() : "";
                lp.gameDir = p.has("gameDir") ? p.get("gameDir").getAsString() : "";
                lp.type = p.has("type") ? p.get("type").getAsString() : "";
                lp.notes = p.has("notes") ? p.get("notes").getAsString() : "";
                lp.created = p.has("created") ? p.get("created").getAsString() : "";
                lp.lastUsed = p.has("lastUsed") ? p.get("lastUsed").getAsString() : "";
                profiles.add(lp);
            }
            NeoKitLogger.info("Read " + profiles.size() + " profiles from launcher_profiles.json");
        } catch (Exception e) {
            NeoKitLogger.error("Failed to read launcher_profiles.json", e);
        }
        return profiles;
    }

    public static int importLauncherProfiles(Path filePath) {
        List<LauncherProfile> profiles = readLauncherProfiles(filePath);
        int imported = 0;
        for (LauncherProfile lp : profiles) {
            String versionId = lp.lastVersionId;
            if (versionId == null || versionId.isEmpty()) continue;

            String versionType = "release";
            if (lp.type.contains("snapshot")) versionType = "snapshot";

            String description = lp.name;
            if (!lp.notes.isEmpty()) description += " - " + lp.notes;
            if (description.isEmpty()) description = "Imported from launcher_profiles.json";

            Version custom = Version.createCustom(versionId, description, versionType);
            custom.setLocalJsonPath("");

            Path versionDir = ConfigManager.getMinecraftDirectory() != null
                    ? Paths.get(ConfigManager.getMinecraftDirectory()).resolve("versions").resolve(versionId)
                    : Paths.get("./minecraft/versions").resolve(versionId);

            if (Files.exists(versionDir.resolve(versionId + ".json"))) {
                custom.setLocalJsonPath(versionDir.resolve(versionId + ".json").toAbsolutePath().toString());
            }
            if (Files.exists(versionDir.resolve(versionId + ".jar"))) {
                custom.setLocalJarPath(versionDir.resolve(versionId + ".jar").toAbsolutePath().toString());
            }

            boolean alreadyExists = customVersions.stream().anyMatch(v -> v.getId().equals(versionId));
            if (!alreadyExists) {
                customVersions.add(custom);
                imported++;
            }
        }
        if (imported > 0) {
            saveCustomVersions();
            NeoKitLogger.info("Imported " + imported + " profiles from launcher_profiles.json");
        }
        return imported;
    }

    public static class LauncherProfile {
        public String id;
        public String name;
        public String lastVersionId;
        public String javaArgs;
        public String gameDir;
        public String type;
        public String notes;
        public String created;
        public String lastUsed;

        @Override
        public String toString() {
            return name + " (" + lastVersionId + ")";
        }
    }
}
