package de.neokit.launcher.optifine;

import com.google.gson.*;
import de.neokit.launcher.config.ConfigManager;
import de.neokit.launcher.utils.NeoKitLogger;

import java.io.File;
import java.io.IOException;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.HttpCookie;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.*;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class OptifineManager {

    private static final String DOWNLOADS_URL = "https://optifine.net/downloads";
    private static final String ADLOADX_URL = "https://optifine.net/adloadx";
    private static final String USER_AGENT = "NeoKitLauncher/1.0.0";

    private static final CookieManager COOKIE_MANAGER = new CookieManager(null, CookiePolicy.ACCEPT_ALL);

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .cookieHandler(COOKIE_MANAGER)
            .build();

    public static class OptifineBuild {
        private final String displayName;
        private final String filename;
        private final String date;
        private final boolean preview;

        public OptifineBuild(String displayName, String filename, String date, boolean preview) {
            this.displayName = displayName;
            this.filename = filename;
            this.date = date;
            this.preview = preview;
        }

        public String getDisplayName() { return displayName; }
        public String getFilename() { return filename; }
        public String getDate() { return date; }
        public boolean isPreview() { return preview; }

        @Override
        public String toString() { return displayName; }
    }

    public static CompletableFuture<List<OptifineBuild>> fetchAvailableBuilds(String mcVersion) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(DOWNLOADS_URL))
                        .header("User-Agent", USER_AGENT)
                        .timeout(Duration.ofSeconds(15))
                        .GET()
                        .build();

                HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
                if (res.statusCode() != 200) {
                    NeoKitLogger.warning("Optifine downloads page returned HTTP " + res.statusCode());
                    return List.of();
                }

                return parseDownloadsHtml(res.body(), mcVersion);
            } catch (Exception e) {
                NeoKitLogger.error("Failed to fetch OptiFine builds", e);
                return List.<OptifineBuild>of();
            }
        });
    }

    private static List<OptifineBuild> parseDownloadsHtml(String html, String mcVersion) {
        List<OptifineBuild> builds = new ArrayList<>();

        String versionHeader = "Minecraft " + Pattern.quote(mcVersion);
        Pattern headerPattern = Pattern.compile("<h2>\\s*Minecraft\\s+" + Pattern.quote(mcVersion) + "\\s*</h2>", Pattern.CASE_INSENSITIVE);

        int headerStart = -1;
        int headerEnd = -1;
        Matcher headerMatcher = headerPattern.matcher(html);

        if (!headerMatcher.find()) {
            return builds;
        }
        headerStart = headerMatcher.end();

        Pattern nextHeader = Pattern.compile("<h2>\\s*Minecraft\\s+");
        Matcher nextMatcher = nextHeader.matcher(html);
        nextMatcher.region(headerStart, html.length());
        if (nextMatcher.find()) {
            headerEnd = nextMatcher.start();
        } else {
            headerEnd = html.length();
        }

        String section = html.substring(headerStart, headerEnd);

        Pattern rowPattern = Pattern.compile(
                "<tr\\s+class='downloadLine\\s+downloadLine(Main|Preview|More)'[^>]*>\\s*" +
                "<td\\s+class='colFile'>([^<]+)</td>\\s*" +
                "<td\\s+class='colDownload'><a\\s+href=\"[^\"]*adloadx\\?f=([^\"]+)\"",
                Pattern.DOTALL
        );

        Matcher rowMatcher = rowPattern.matcher(section);
        while (rowMatcher.find()) {
            String type = rowMatcher.group(1);
            String displayName = rowMatcher.group(2).trim();
            String filename = rowMatcher.group(3).trim();

            filename = filename.replace("&amp;", "&");
            boolean isPreview = "Preview".equals(type);

            builds.add(new OptifineBuild(displayName, filename, "", isPreview));
        }

        return builds;
    }

    public static CompletableFuture<Boolean> downloadOptifine(String filename, Path targetDir) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                String cleanFilename = filename.contains("&") ? filename.substring(0, filename.indexOf('&')) : filename;
                Path targetPath = targetDir.resolve(cleanFilename);
                if (Files.exists(targetPath)) {
                    NeoKitLogger.info("OptiFine already downloaded: " + filename);
                    return true;
                }

                NeoKitLogger.info("Fetching OptiFine download page for: " + filename);
                String adloadxUrl = ADLOADX_URL + "?f=" + filename;

                HttpRequest adloadxReq = HttpRequest.newBuilder()
                        .uri(URI.create(adloadxUrl))
                        .header("User-Agent", USER_AGENT)
                        .timeout(Duration.ofSeconds(15))
                        .GET()
                        .build();

                HttpResponse<String> adloadxRes = HTTP.send(adloadxReq, HttpResponse.BodyHandlers.ofString());
                if (adloadxRes.statusCode() != 200) {
                    NeoKitLogger.warning("OptiFine adloadx page returned HTTP " + adloadxRes.statusCode());
                    return false;
                }

                String downloadxUrl = extractDownloadxUrl(adloadxRes.body(), filename);
                if (downloadxUrl == null) {
                    NeoKitLogger.warning("Could not extract downloadx URL from adloadx page");
                    return false;
                }

                COOKIE_MANAGER.put(URI.create("https://optifine.net"), 
                    java.util.Map.of("Set-Cookie", java.util.List.of("ofAdPage=Test; Path=/; Max-Age=86400")));

                NeoKitLogger.info("Downloading OptiFine from: " + downloadxUrl);
                Files.createDirectories(targetDir);

                HttpRequest downloadReq = HttpRequest.newBuilder()
                        .uri(URI.create(downloadxUrl))
                        .header("User-Agent", USER_AGENT)
                        .timeout(Duration.ofSeconds(120))
                        .GET()
                        .build();

                HttpResponse<java.io.InputStream> downloadRes = HTTP.send(downloadReq, HttpResponse.BodyHandlers.ofInputStream());

                int statusCode = downloadRes.statusCode();
                if (statusCode == 200) {
                    Files.copy(downloadRes.body(), targetPath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    NeoKitLogger.info("Downloaded OptiFine: " + filename + " (" + Files.size(targetPath) + " bytes)");
                    return true;
                } else if (statusCode == 302 || statusCode == 301) {
                    String redirectUrl = downloadRes.headers().firstValue("Location").orElse(null);
                    if (redirectUrl != null) {
                        NeoKitLogger.info("Following redirect to: " + redirectUrl);
                        HttpRequest redirectReq = HttpRequest.newBuilder()
                                .uri(URI.create(redirectUrl))
                                .header("User-Agent", USER_AGENT)
                                .timeout(Duration.ofSeconds(120))
                                .GET()
                                .build();
                        HttpResponse<java.io.InputStream> redirectRes = HTTP.send(redirectReq, HttpResponse.BodyHandlers.ofInputStream());
                        if (redirectRes.statusCode() == 200) {
                            Files.copy(redirectRes.body(), targetPath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                            NeoKitLogger.info("Downloaded OptiFine: " + filename + " (" + Files.size(targetPath) + " bytes)");
                            return true;
                        }
                    }
                    NeoKitLogger.warning("OptiFine download redirect failed: HTTP " + statusCode);
                    return false;
                } else {
                    NeoKitLogger.warning("OptiFine download failed: HTTP " + statusCode);
                    return false;
                }
            } catch (Exception e) {
                NeoKitLogger.error("Failed to download OptiFine: " + filename, e);
                return false;
            }
        });
    }

    private static String extractDownloadxUrl(String html, String filename) {
        Pattern p = Pattern.compile("href=['\"]([^'\"]*downloadx\\?f=[^'\"]*)['\"]");
        Matcher m = p.matcher(html);
        if (m.find()) {
            String url = m.group(1).replace("&amp;", "&");
            if (url.startsWith("downloadx")) {
                return "https://optifine.net/" + url;
            }
            return url;
        }
        return null;
    }

    public static Path detectOptifine(Path mcDir, String versionId) {
        String[] searchDirs = {
            "versions" + File.separator + versionId + File.separator + "optifine",
            "versions" + File.separator + versionId + File.separator + "mods",
            "mods",
            "optifine",
            "libraries" + File.separator + "optifine"
        };

        String versionPattern = versionId.toLowerCase();
        for (String dir : searchDirs) {
            Path searchDir = mcDir.resolve(dir);
            if (!Files.exists(searchDir)) continue;

            try (var stream = Files.walk(searchDir, 3)) {
                var optifine = stream
                    .filter(p -> {
                        String name = p.getFileName().toString().toLowerCase();
                        return name.contains("optifine") && name.endsWith(".jar") && name.contains(versionPattern);
                    })
                    .findFirst();
                if (optifine.isPresent()) {
                    return optifine.get();
                }
            } catch (Exception e) {
                // skip
            }
        }
        return null;
    }

    public static boolean isOptifineAvailable(Path mcDir, String versionId) {
        return detectOptifine(mcDir, versionId) != null;
    }

    public static Path downloadOptifineForVersion(String mcVersion, Path mcDir) throws Exception {
        List<OptifineBuild> builds = fetchAvailableBuilds(mcVersion).get();
        if (builds.isEmpty()) {
            throw new IllegalStateException("No OptiFine builds available for Minecraft " + mcVersion + " on optifine.net");
        }

        List<OptifineBuild> stable = builds.stream()
                .filter(b -> !b.isPreview())
                .collect(Collectors.toList());
        OptifineBuild build = stable.isEmpty() ? builds.get(0) : stable.get(0);
        NeoKitLogger.info("Downloading OptiFine (stable): " + build.getDisplayName() + " (" + build.getFilename() + ")");

        Path targetDir = mcDir.resolve("libraries").resolve("optifine");
        boolean success = downloadOptifine(build.getFilename(), targetDir).get();
        if (!success) {
            throw new IllegalStateException("Failed to download OptiFine for Minecraft " + mcVersion);
        }

        String cleanFilename = build.getFilename();
        if (cleanFilename.contains("&")) {
            cleanFilename = cleanFilename.substring(0, cleanFilename.indexOf('&'));
        }
        return targetDir.resolve(cleanFilename);
    }

    private static boolean hasLibrary(JsonObject root, String artifact, String requiredUrl) {
        if (!root.has("libraries")) return false;
        for (JsonElement el : root.getAsJsonArray("libraries")) {
            if (!el.isJsonObject()) continue;
            JsonObject lib = el.getAsJsonObject();
            if (!lib.has("name")) continue;
            String name = lib.get("name").getAsString();
            if (!name.contains(artifact)) continue;
            if (requiredUrl != null) {
                String url = lib.has("url") ? lib.get("url").getAsString() : "";
                if (!url.equals(requiredUrl)) return false;
            }
            return true;
        }
        return false;
    }

    private static String getOptifineTweakClass(Path optifineJar) {
        try (var zip = new java.util.zip.ZipFile(optifineJar.toFile())) {
            var entry = zip.getEntry("META-INF/MANIFEST.MF");
            if (entry != null) {
                try (var is = zip.getInputStream(entry); var reader = new java.io.BufferedReader(new java.io.InputStreamReader(is))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        line = line.trim();
                        if (line.startsWith("TweakClass:")) {
                            String tweakClass = line.substring("TweakClass:".length()).trim();
                            if (tweakClass.contains("OptiFineTweaker")) {
                                return "optifine.OptiFineTweaker";
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            NeoKitLogger.warning("Failed to read OptiFine manifest: " + e.getMessage());
        }
        return "optifine.OptiFineTweaker";
    }

    public static String prepareOptifineVersion(String baseVersionId, Path mcDir) throws Exception {
        Path baseVersionDir = mcDir.resolve("versions").resolve(baseVersionId);
        Path baseJsonPath = baseVersionDir.resolve(baseVersionId + ".json");
        Path baseJarPath = baseVersionDir.resolve(baseVersionId + ".jar");

        if (!Files.exists(baseJsonPath)) {
            throw new IllegalStateException("Base version JSON not found: " + baseJsonPath);
        }

        String optifineVersionId = baseVersionId + "-OptiFine";
        Path optifineVersionDir = mcDir.resolve("versions").resolve(optifineVersionId);
        Path optifineJsonPath = optifineVersionDir.resolve(optifineVersionId + ".json");
        Path optifineJarPath = optifineVersionDir.resolve(optifineVersionId + ".jar");

        boolean modernForge = false;
        try {
            JsonObject baseRoot = JsonParser.parseString(Files.readString(baseJsonPath)).getAsJsonObject();
            String baseMainClass = baseRoot.has("mainClass") ? baseRoot.get("mainClass").getAsString() : "";
            modernForge = baseMainClass.contains("modlauncher");
        } catch (Exception ignored) {
        }

        if (Files.exists(optifineJsonPath) && Files.exists(optifineJarPath)) {
            boolean valid = true;
            try {
                String existingJson = Files.readString(optifineJsonPath);
                JsonObject existingRoot = JsonParser.parseString(existingJson).getAsJsonObject();
                if (existingRoot.has("inheritsFrom")) {
                    valid = false;
                }
                if (valid && (!existingRoot.has("id") || !optifineVersionId.equals(existingRoot.get("id").getAsString()))) {
                    valid = false;
                }
                boolean existingForge = existingRoot.has("neokitOptifineForge") && existingRoot.get("neokitOptifineForge").getAsBoolean();
                if (valid && existingForge != modernForge) {
                    valid = false;
                }
                if (valid && existingForge) {
                    if (!existingRoot.has("mainClass") || existingRoot.get("mainClass").getAsString().isEmpty()) {
                        valid = false;
                    }
                } else {
                    if (valid && (!existingRoot.has("mainClass") || !"de.neokit.launcher.optifine.LaunchWrapperPatcher".equals(existingRoot.get("mainClass").getAsString()))) {
                        valid = false;
                    }
                    if (valid && !hasLibrary(existingRoot, "launchwrapper", null)) {
                        valid = false;
                    }
                    if (valid && !hasLibrary(existingRoot, "optifine:OptiFine", null)) {
                        valid = false;
                    }
                    if (valid && !hasLibrary(existingRoot, "asm-all", null)
                            && !hasLibrary(existingRoot, "asm-debug-all", "https://repo1.maven.org/maven2/")) {
                        valid = false;
                    }
                }
            } catch (Exception e) {
                valid = false;
            }
            if (valid) {
                NeoKitLogger.info("OptiFine version already prepared: " + optifineVersionId);
                return optifineVersionId;
            }
            NeoKitLogger.info("Existing OptiFine JSON is incomplete, regenerating...");
            try { Files.delete(optifineJarPath); } catch (Exception ignored) {}
            try { Files.delete(optifineJsonPath); } catch (Exception ignored) {}
        }

        Path optifineJar = detectOptifine(mcDir, baseVersionId);
        if (optifineJar == null) {
            NeoKitLogger.info("No local OptiFine JAR found for " + baseVersionId + ", downloading from optifine.net...");
            optifineJar = downloadOptifineForVersion(baseVersionId, mcDir);
        }

        Files.createDirectories(optifineVersionDir);

        String baseJson = Files.readString(baseJsonPath);
        JsonObject root = JsonParser.parseString(baseJson).getAsJsonObject();
        root.addProperty("id", optifineVersionId);

        if (modernForge) {
            root.addProperty("neokitOptifineForge", true);
            Files.copy(baseJarPath, optifineJarPath, StandardCopyOption.REPLACE_EXISTING);

            Path modsDir = optifineVersionDir.resolve("mods");
            Files.createDirectories(modsDir);
            String ofName = optifineJar.getFileName().toString();
            if (!ofName.endsWith(".jar")) ofName = ofName + ".jar";
            Files.copy(optifineJar, modsDir.resolve(ofName), StandardCopyOption.REPLACE_EXISTING);
            Path baseMods = baseVersionDir.resolve("mods");
            if (Files.isDirectory(baseMods)) {
                try (var stream = Files.list(baseMods)) {
                    for (Path mod : stream.filter(p -> p.toString().endsWith(".jar")).collect(Collectors.toList())) {
                        Path target = modsDir.resolve(mod.getFileName().toString());
                        if (!Files.exists(target)) {
                            Files.copy(mod, target);
                        }
                    }
                }
            }
            NeoKitLogger.info("Installed OptiFine as Forge mod for " + baseVersionId + " (" + ofName + ")");
        } else {
            root.remove("neokitOptifineForge");
            NeoKitLogger.info("Preparing OptiFine as separate library for " + baseVersionId);
            Files.copy(baseJarPath, optifineJarPath, StandardCopyOption.REPLACE_EXISTING);

            String tweakClass = getOptifineTweakClass(optifineJar);
            root.addProperty("mainClass", "de.neokit.launcher.optifine.LaunchWrapperPatcher");

            if (root.has("minecraftArguments")) {
                String mcArgs = root.get("minecraftArguments").getAsString();
                if (!mcArgs.contains("tweakClass")) {
                    root.addProperty("minecraftArguments", mcArgs + " --tweakClass " + tweakClass);
                }
            } else if (root.has("arguments") && root.getAsJsonObject("arguments").has("game")) {
                JsonArray gameArgs = root.getAsJsonObject("arguments").getAsJsonArray("game");
                boolean hasTweak = false;
                for (JsonElement e : gameArgs) {
                    if (e.isJsonPrimitive() && e.getAsString().contains("tweakClass")) {
                        hasTweak = true;
                        break;
                    }
                }
                if (!hasTweak) {
                    gameArgs.add(new JsonPrimitive("--tweakClass"));
                    gameArgs.add(new JsonPrimitive(tweakClass));
                }
            }

            JsonArray libraries = root.has("libraries") ? root.getAsJsonArray("libraries") : new JsonArray();

            String ofFilename = optifineJar.getFileName().toString();
            String ofVersion = ofFilename.replaceFirst("(?i)^OptiFine[-_]", "").replaceFirst("\\.jar$", "");
            Path ofLibDir = mcDir.resolve("libraries").resolve("optifine").resolve("OptiFine").resolve(ofVersion);
            Path ofLibJar = ofLibDir.resolve("OptiFine-" + ofVersion + ".jar");
            Files.createDirectories(ofLibDir);
            Files.copy(optifineJar, ofLibJar, StandardCopyOption.REPLACE_EXISTING);
            NeoKitLogger.info("Registered OptiFine library: " + ofLibJar.toAbsolutePath());

            boolean hasOptifineLib = false;
            for (JsonElement lib : libraries) {
                if (lib.isJsonObject()) {
                    String name = lib.getAsJsonObject().has("name") ? lib.getAsJsonObject().get("name").getAsString() : "";
                    if (name.contains("optifine:OptiFine")) hasOptifineLib = true;
                }
            }
            if (!hasOptifineLib) {
                JsonObject ofLib = new JsonObject();
                ofLib.addProperty("name", "optifine:OptiFine:" + ofVersion);
                libraries.add(ofLib);
            }

            boolean hasLaunchWrapper = false;
            for (JsonElement lib : libraries) {
                if (lib.isJsonObject()) {
                    String name = lib.getAsJsonObject().has("name") ? lib.getAsJsonObject().get("name").getAsString() : "";
                    if (name.contains("launchwrapper")) hasLaunchWrapper = true;
                }
            }

            if (!hasLaunchWrapper) {
                JsonObject lw = new JsonObject();
                lw.addProperty("name", "net.minecraft:launchwrapper:1.12");
                lw.addProperty("url", "https://libraries.minecraft.net/");
                libraries.add(lw);
            }

            boolean hasAsm = false;
            for (JsonElement lib : libraries) {
                if (lib.isJsonObject()) {
                    String name = lib.getAsJsonObject().has("name") ? lib.getAsJsonObject().get("name").getAsString() : "";
                    if (name.contains("asm-debug-all") || name.contains("asm-all")) hasAsm = true;
                }
            }

            if (!hasAsm) {
                JsonObject asm = new JsonObject();
                asm.addProperty("name", "org.ow2.asm:asm-debug-all:5.0.3");
                asm.addProperty("url", "https://repo1.maven.org/maven2/");
                libraries.add(asm);
            }

            root.add("libraries", libraries);
        }

        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        Files.writeString(optifineJsonPath, gson.toJson(root));

        NeoKitLogger.info("Created patched OptiFine version: " + optifineVersionId);
        return optifineVersionId;
    }

    private static void mergeOptifineIntoClientJar(Path baseJar, Path optifineJar, Path outputJar) throws IOException {
        try (
            java.util.jar.JarOutputStream jarOut = new java.util.jar.JarOutputStream(Files.newOutputStream(outputJar))
        ) {
            java.util.Set<String> written = new java.util.HashSet<>();

            try (java.util.zip.ZipInputStream ofIn = new java.util.zip.ZipInputStream(Files.newInputStream(optifineJar))) {
                java.util.zip.ZipEntry entry;
                while ((entry = ofIn.getNextEntry()) != null) {
                    if (entry.isDirectory()) continue;
                    String name = entry.getName();
                    if (name.startsWith("META-INF/")) {
                        ofIn.closeEntry();
                        continue;
                    }
                    if (written.add(name)) {
                        jarOut.putNextEntry(new java.util.zip.ZipEntry(name));
                        ofIn.transferTo(jarOut);
                        jarOut.closeEntry();
                    }
                    ofIn.closeEntry();
                }
            }

            try (java.util.zip.ZipInputStream baseIn = new java.util.zip.ZipInputStream(Files.newInputStream(baseJar))) {
                java.util.zip.ZipEntry entry;
                while ((entry = baseIn.getNextEntry()) != null) {
                    if (entry.isDirectory()) continue;
                    String name = entry.getName();
                    // Skip all signature files from base JAR to avoid SHA-256 digest errors
                    if (name.startsWith("META-INF/") && 
                        (name.endsWith(".SF") || name.endsWith(".DSA") || name.endsWith(".RSA") || 
                         name.endsWith(".MF") || name.equals("META-INF/MANIFEST.MF"))) {
                        baseIn.closeEntry();
                        continue;
                    }
                    if (written.add(name)) {
                        jarOut.putNextEntry(new java.util.zip.ZipEntry(name));
                        baseIn.transferTo(jarOut);
                        jarOut.closeEntry();
                    }
                    baseIn.closeEntry();
                }
            }

            NeoKitLogger.info("Merged OptiFine into client JAR: " + written.size() + " entries (" +
                Files.size(outputJar) + " bytes)");
        }
    }
}
