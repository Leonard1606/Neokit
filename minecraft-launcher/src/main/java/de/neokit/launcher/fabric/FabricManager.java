package de.neokit.launcher.fabric;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.neokit.launcher.framework.ServiceRegistry;
import de.neokit.launcher.service.InstallerCallbacks;
import de.neokit.launcher.service.VersionFileService;
import de.neokit.launcher.utils.NeoKitLogger;
import de.neokit.launcher.version_manager.VersionManager;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class FabricManager {

    private static final String META_BASE_URL = "https://meta.fabricmc.net/v2";
    private static final String USER_AGENT = "NeoKitLauncher/1.0.0";
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private FabricManager() {
    }

    public static String getLatestLoaderVersion(String gameVersion) throws IOException, InterruptedException {
        return getLatestLoaderVersion(gameVersion, InstallerCallbacks.NONE);
    }

    public static String getLatestLoaderVersion(String gameVersion, InstallerCallbacks callbacks)
            throws IOException, InterruptedException {
        callbacks.checkCancelled();
        callbacks.onStart("Checking Fabric loader availability...");
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(META_BASE_URL + "/versions/loader/" + gameVersion))
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build();
        HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() != 200) {
            throw new IOException("Fabric meta HTTP " + res.statusCode());
        }
        JsonArray arr = JsonParser.parseString(res.body()).getAsJsonArray();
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
        throw new IOException("No Fabric loader available for " + gameVersion);
    }

    public static JsonObject fetchProfileJson(String gameVersion, String loaderVersion) throws IOException, InterruptedException {
        return fetchProfileJson(gameVersion, loaderVersion, InstallerCallbacks.NONE);
    }

    public static JsonObject fetchProfileJson(String gameVersion, String loaderVersion,
                                              InstallerCallbacks callbacks) throws IOException, InterruptedException {
        callbacks.checkCancelled();
        callbacks.onStart("Fetching Fabric profile...");
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(META_BASE_URL + "/versions/loader/" + gameVersion + "/" + loaderVersion + "/profile/json"))
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build();
        HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() != 200) {
            throw new IOException("Fabric profile HTTP " + res.statusCode());
        }
        return JsonParser.parseString(res.body()).getAsJsonObject();
    }

    public static String prepareFabricVersion(String baseVersionId, Path mcDir) throws Exception {
        return prepareFabricVersion(baseVersionId, mcDir, InstallerCallbacks.NONE);
    }

    public static String prepareFabricVersion(String baseVersionId, Path mcDir,
                                              InstallerCallbacks callbacks) throws Exception {
        callbacks.checkCancelled();
        callbacks.onStart("Preparing Minecraft files for Fabric...");
        Path baseVersionDir = mcDir.resolve("versions").resolve(baseVersionId);
        Path baseJsonPath = baseVersionDir.resolve(baseVersionId + ".json");
        Path baseJarPath = baseVersionDir.resolve(baseVersionId + ".jar");

        if (!Files.exists(baseJsonPath) || !Files.exists(baseJarPath)) {
            callbacks.checkCancelled();
            VersionFileService vfs = ServiceRegistry.getInstance().get(VersionFileService.class);
            var baseVersion = VersionManager.findVersion(baseVersionId)
                    .orElseThrow(() -> new IllegalStateException("Version not found: " + baseVersionId));
            Files.createDirectories(baseVersionDir);
            if (!Files.exists(baseJsonPath)) {
                callbacks.checkCancelled();
                if (baseVersion.getUrl() == null || baseVersion.getUrl().isEmpty()) {
                    throw new IllegalStateException("No version JSON available for: " + baseVersionId);
                }
                vfs.downloadVersionJson(baseVersion, baseVersionDir, baseJsonPath);
            }
            if (!Files.exists(baseJarPath)) {
                callbacks.checkCancelled();
                vfs.downloadClientJar(baseVersion, baseVersionDir, baseJarPath, baseJsonPath);
            }
        }

        callbacks.checkCancelled();
        String fabricVersionId = baseVersionId + "-fabric";
        Path fabricVersionDir = mcDir.resolve("versions").resolve(fabricVersionId);
        Path fabricJsonPath = fabricVersionDir.resolve(fabricVersionId + ".json");
        Path fabricJarPath = fabricVersionDir.resolve(fabricVersionId + ".jar");

        if (Files.exists(fabricJsonPath) && Files.exists(fabricJarPath)) {
            NeoKitLogger.info("Fabric version already exists: " + fabricVersionId);
            VersionManager.registerFabricVersion(fabricVersionId, baseVersionId);
            return fabricVersionId;
        }

        String loaderVersion = getLatestLoaderVersion(baseVersionId, callbacks);
        callbacks.checkCancelled();
        JsonObject profile = fetchProfileJson(baseVersionId, loaderVersion, callbacks);
        NeoKitLogger.info("Installing Fabric loader " + loaderVersion + " for " + baseVersionId);

        callbacks.onStart("Building Fabric version profile...");
        JsonObject merged = flattenBaseJson(JsonParser.parseString(Files.readString(baseJsonPath)).getAsJsonObject(), mcDir);
        merged.addProperty("id", fabricVersionId);
        if (profile.has("mainClass")) {
            merged.addProperty("mainClass", profile.get("mainClass").getAsString());
        }
        if (profile.has("type")) merged.addProperty("type", profile.get("type").getAsString());

        JsonArray libraries = merged.has("libraries") ? merged.getAsJsonArray("libraries") : new JsonArray();
        JsonArray profileLibraries = profile.has("libraries") ? profile.getAsJsonArray("libraries") : new JsonArray();
        Set<String> existing = new HashSet<>();
        for (JsonElement el : libraries) {
            if (el.isJsonObject() && el.getAsJsonObject().has("name")) {
                existing.add(el.getAsJsonObject().get("name").getAsString());
            }
        }
        for (JsonElement el : profileLibraries) {
            if (el.isJsonObject() && el.getAsJsonObject().has("name")
                    && !existing.contains(el.getAsJsonObject().get("name").getAsString())) {
                libraries.add(el);
                existing.add(el.getAsJsonObject().get("name").getAsString());
            }
        }
        merged.add("libraries", libraries);

        JsonArray profileJvm = profile.has("arguments") && profile.getAsJsonObject("arguments").has("jvm")
                ? profile.getAsJsonObject("arguments").getAsJsonArray("jvm") : new JsonArray();

        if (merged.has("arguments") && merged.getAsJsonObject("arguments").has("jvm")) {
            JsonArray jvm = merged.getAsJsonObject("arguments").getAsJsonArray("jvm");
            for (JsonElement el : profileJvm) {
                boolean present = false;
                for (JsonElement existingEl : jvm) {
                    if (existingEl.equals(el)) {
                        present = true;
                        break;
                    }
                }
                if (!present) jvm.add(el);
            }
        } else {
            JsonObject args = new JsonObject();
            JsonArray game = new JsonArray();
            if (merged.has("minecraftArguments")) {
                for (String token : merged.get("minecraftArguments").getAsString().split(" ")) {
                    if (!token.isEmpty()) game.add(token);
                }
                merged.remove("minecraftArguments");
            }
            args.add("game", game);
            JsonArray jvm = new JsonArray();
            for (JsonElement el : profileJvm) jvm.add(el);
            args.add("jvm", jvm);
            merged.add("arguments", args);
        }

        Files.createDirectories(fabricVersionDir);
        Files.writeString(fabricJsonPath, GSON.toJson(merged));

        if (Files.exists(baseJarPath)) {
            callbacks.checkCancelled();
            Files.copy(baseJarPath, fabricJarPath, StandardCopyOption.REPLACE_EXISTING);
        }

        Path baseModsDir = baseVersionDir.resolve("mods");
        Path fabricModsDir = fabricVersionDir.resolve("mods");
        if (Files.isDirectory(baseModsDir)) {
            Files.createDirectories(fabricModsDir);
            try (var stream = Files.list(baseModsDir)) {
                for (Path p : stream.filter(f -> f.getFileName().toString().endsWith(".jar")).toList()) {
                    callbacks.checkCancelled();
                    Path dest = fabricModsDir.resolve(p.getFileName());
                    try {
                        if (!Files.exists(dest)) Files.copy(p, dest);
                    } catch (IOException e) {
                        NeoKitLogger.warning("Failed to copy mod " + p + ": " + e.getMessage());
                    }
                }
            }
        }

        callbacks.checkCancelled();
        VersionManager.registerFabricVersion(fabricVersionId, baseVersionId);
        NeoKitLogger.info("Created Fabric version: " + fabricVersionId + " (loader " + loaderVersion + ")");
        return fabricVersionId;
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

    public static boolean isFabricVersion(String versionId, Path mcDir) {
        if (versionId == null) return false;
        if (versionId.toLowerCase().endsWith("-fabric")) return true;
        Path json = mcDir.resolve("versions").resolve(versionId).resolve(versionId + ".json");
        if (Files.exists(json)) {
            try {
                JsonObject root = JsonParser.parseString(Files.readString(json)).getAsJsonObject();
                if (root.has("mainClass")
                        && root.get("mainClass").getAsString().toLowerCase().contains("fabric")) {
                    return true;
                }
            } catch (Exception ignored) {
            }
        }
        return false;
    }

    public static boolean hasFabricVersion(Path mcDir) {
        Path versionsDir = mcDir.resolve("versions");
        if (!Files.isDirectory(versionsDir)) return false;
        try (var stream = Files.list(versionsDir)) {
            return stream.filter(Files::isDirectory)
                    .anyMatch(p -> isFabricVersion(p.getFileName().toString(), mcDir));
        } catch (IOException e) {
            NeoKitLogger.warning("Failed to scan versions for Fabric: " + e.getMessage());
        }
        return false;
    }
}
