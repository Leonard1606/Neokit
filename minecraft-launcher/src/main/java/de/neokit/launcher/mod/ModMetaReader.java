package de.neokit.launcher.mod;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.neokit.launcher.utils.NeoKitLogger;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class ModMetaReader {

    private ModMetaReader() {}

    /**
     * Stage 1+2: Liest die Mod-Metadaten aus einer .jar/.zip-Datei.
     * Erkennt Fabric, Quilt, Forge (mods.toml), Legacy-Forge (mcmod.info) und OptiFine.
     * Gibt null zurück, wenn die Datei keine erkannte Mod ist.
     */
    public static ModMeta readMeta(Path file) {
        if (file == null || !Files.exists(file)) return null;
        String lower = file.getFileName().toString().toLowerCase(Locale.ROOT);
        if (!lower.endsWith(".jar") && !lower.endsWith(".zip")) return null;

        try (ZipFile zip = new ZipFile(file.toFile())) {
            ModMeta optifine = detectOptifine(zip);
            if (optifine != null) return optifine;

            ZipEntry quilt = zip.getEntry("quilt.mod.json");
            if (quilt != null) {
                ModMeta meta = parseQuilt(readEntry(zip, quilt));
                if (meta != null) return meta;
            }

            ZipEntry fabric = zip.getEntry("fabric.mod.json");
            if (fabric != null) {
                ModMeta meta = parseFabric(readEntry(zip, fabric));
                if (meta != null) return meta;
            }

            ZipEntry neoforge = zip.getEntry("META-INF/neoforge.mods.toml");
            if (neoforge != null) {
                ModMeta meta = parseForgeToml(readEntry(zip, neoforge), ModMeta.LOADER_NEOFORGE);
                if (meta != null) return meta;
            }

            ZipEntry forge = zip.getEntry("META-INF/mods.toml");
            if (forge != null) {
                ModMeta meta = parseForgeToml(readEntry(zip, forge), ModMeta.LOADER_FORGE);
                if (meta != null) return meta;
            }

            ZipEntry mcmodInfo = zip.getEntry("mcmod.info");
            if (mcmodInfo != null) {
                ModMeta meta = parseMcmodInfo(readEntry(zip, mcmodInfo));
                if (meta != null) return meta;
            }
        } catch (Exception e) {
            NeoKitLogger.warning("Failed to read mod metadata from " + file.getFileName() + ": " + e.getMessage());
            return null;
        }
        return null;
    }

    private static String readEntry(ZipFile zip, ZipEntry entry) throws java.io.IOException {
        try (InputStream is = zip.getInputStream(entry)) {
            BufferedReader r = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            char[] buf = new char[8192];
            int n;
            while ((n = r.read(buf)) > 0) {
                sb.append(buf, 0, n);
            }
            return sb.toString();
        }
    }

    private static ModMeta detectOptifine(ZipFile zip) {
        boolean hasTweaker = false;
        boolean hasInstaller = false;
        boolean hasOptifinePkg = false;
        java.util.Enumeration<? extends ZipEntry> entries = zip.entries();
        while (entries.hasMoreElements()) {
            String name = entries.nextElement().getName();
            if (name.equals("optifine/Installer.class") || name.equals("optifine/OptiFineInstaller.class")) {
                hasInstaller = true;
            }
            if (name.equals("optifine/OptiFineTweaker.class")) {
                hasTweaker = true;
            }
            if (name.startsWith("optifine/")) {
                hasOptifinePkg = true;
            }
        }
        if (!hasInstaller && !hasTweaker && !hasOptifinePkg) return null;

        ModMeta meta = new ModMeta();
        meta.setModId("optifine");
        meta.setName("OptiFine");
        meta.addLoader(ModMeta.LOADER_OPTIFINE);
        ZipEntry mf = zip.getEntry("META-INF/MANIFEST.MF");
        if (mf != null) {
            try {
                String manifest = readEntry(zip, mf);
                String version = extractManifestValue(manifest, "Implementation-Version");
                if (version != null && !version.isEmpty()) {
                    meta.setVersion(version);
                }
                if (manifest.contains("TweakClass:") && manifest.contains("OptiFineTweaker")) {
                    hasTweaker = true;
                }
            } catch (Exception ignored) {}
        }
        meta.setOptifineInstaller(hasInstaller);
        meta.setOptifinePackaged(hasTweaker || !hasInstaller);
        return meta;
    }

    private static String extractManifestValue(String manifest, String key) {
        for (String line : manifest.split("\\r?\\n")) {
            String t = line.trim();
            if (t.startsWith(key + ":")) {
                return t.substring(key.length() + 1).trim();
            }
        }
        return null;
    }

    private static String sideValue(JsonElement value) {
        if (value == null || value.isJsonNull()) return "";
        if (value.isJsonPrimitive()) {
            if (value.getAsJsonPrimitive().isBoolean()) {
                return value.getAsBoolean() ? "required" : "unsupported";
            }
            return value.getAsString();
        }
        return "";
    }

    private static ModMeta parseFabric(String json) {
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            if (!root.has("id")) return null;
            ModMeta meta = new ModMeta();
            meta.setModId(root.get("id").getAsString());
            meta.setName(root.has("name") ? root.get("name").getAsString() : meta.getModId());
            meta.setVersion(root.has("version") ? root.get("version").getAsString() : "");
            meta.setDescription(root.has("description") ? root.get("description").getAsString() : "");
            meta.addLoader(ModMeta.LOADER_FABRIC);

            if (root.has("environment")) {
                JsonElement environment = root.get("environment");
                if (environment.isJsonPrimitive()) {
                    String side = environment.getAsString();
                    if ("client".equalsIgnoreCase(side) || "*".equals(side)) meta.setClientSide("required");
                    if ("server".equalsIgnoreCase(side) || "*".equals(side)) meta.setServerSide("required");
                    if ("*".equals(side)) {
                        meta.setClientSide("required");
                        meta.setServerSide("required");
                    }
                } else if (environment.isJsonObject()) {
                    JsonObject env = environment.getAsJsonObject();
                    if (env.has("client")) meta.setClientSide(sideValue(env.get("client")));
                    if (env.has("server")) meta.setServerSide(sideValue(env.get("server")));
                }
            }

            JsonObject depends = root.has("depends") ? root.getAsJsonObject("depends") : null;
            if (depends != null) {
                for (Map.Entry<String, JsonElement> e : depends.entrySet()) {
                    String dep = e.getKey();
                    String range = e.getValue().isJsonPrimitive() ? e.getValue().getAsString() : "";
                    if ("minecraft".equals(dep)) {
                        meta.setMinecraftVersionRange(range);
                    } else if (!"fabricloader".equals(dep)) {
                        meta.getRequiredMods().add(dep);
                    }
                }
            }
            JsonObject conflicts = root.has("conflicts") ? root.getAsJsonObject("conflicts") : null;
            if (conflicts != null) {
                for (Map.Entry<String, JsonElement> e : conflicts.entrySet()) {
                    if (!"fabricloader".equals(e.getKey()) && !"minecraft".equals(e.getKey())) {
                        meta.getIncompatibleWith().add(e.getKey());
                    }
                }
            }
            return meta;
        } catch (Exception e) {
            NeoKitLogger.warning("Failed to parse fabric.mod.json: " + e.getMessage());
            return null;
        }
    }

    private static ModMeta parseQuilt(String json) {
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            if (!root.has("quilt_loader")) return null;
            JsonObject loader = root.getAsJsonObject("quilt_loader");
            if (!loader.has("id")) return null;
            ModMeta meta = new ModMeta();
            meta.setModId(loader.get("id").getAsString());
            meta.setVersion(loader.has("version") ? loader.get("version").getAsString() : "");
            if (loader.has("metadata")) {
                JsonObject md = loader.getAsJsonObject("metadata");
                meta.setName(md.has("name") ? md.get("name").getAsString() : meta.getModId());
                meta.setDescription(md.has("description") ? md.get("description").getAsString() : "");
            } else {
                meta.setName(meta.getModId());
            }
            meta.addLoader(ModMeta.LOADER_QUILT);
            meta.addLoader(ModMeta.LOADER_FABRIC);

            if (loader.has("metadata")) {
                JsonObject md = loader.getAsJsonObject("metadata");
                if (md.has("environment")) {
                    JsonElement environment = md.get("environment");
                    if (environment.isJsonObject()) {
                        JsonObject env = environment.getAsJsonObject();
                        if (env.has("client")) meta.setClientSide(sideValue(env.get("client")));
                        if (env.has("server")) meta.setServerSide(sideValue(env.get("server")));
                    }
                }
            }

            JsonObject depends = loader.has("depends") ? loader.getAsJsonObject("depends") : null;
            if (depends != null) {
                for (Map.Entry<String, JsonElement> e : depends.entrySet()) {
                    String dep = e.getKey();
                    String range = e.getValue().isJsonPrimitive() ? e.getValue().getAsString() : "";
                    if ("minecraft".equals(dep)) {
                        meta.setMinecraftVersionRange(range);
                    } else if (!"quilt_loader".equals(dep) && !"fabricloader".equals(dep)) {
                        meta.getRequiredMods().add(dep);
                    }
                }
            }
            return meta;
        } catch (Exception e) {
            NeoKitLogger.warning("Failed to parse quilt.mod.json: " + e.getMessage());
            return null;
        }
    }

    private static ModMeta parseMcmodInfo(String json) {
        try {
            JsonElement rootEl = JsonParser.parseString(json);
            JsonArray arr = rootEl.isJsonArray() ? rootEl.getAsJsonArray() : new JsonArray();
            for (JsonElement el : arr) {
                JsonObject obj = el.getAsJsonObject();
                if (!obj.has("modid")) continue;
                ModMeta meta = new ModMeta();
                meta.setModId(obj.get("modid").getAsString());
                meta.setName(obj.has("name") ? obj.get("name").getAsString() : meta.getModId());
                meta.setVersion(obj.has("version") ? obj.get("version").getAsString() : "");
                meta.setDescription(obj.has("description") ? obj.get("description").getAsString() : "");
                if (obj.has("mcversion")) {
                    meta.setMinecraftVersionRange(obj.get("mcversion").getAsString());
                }
                meta.addLoader(ModMeta.LOADER_FORGE);
                if (obj.has("requiredMods")) {
                    for (JsonElement dep : obj.getAsJsonArray("requiredMods")) {
                        if (dep.isJsonPrimitive()) meta.getRequiredMods().add(dep.getAsString());
                    }
                }
                return meta;
            }
            return null;
        } catch (Exception e) {
            NeoKitLogger.warning("Failed to parse mcmod.info: " + e.getMessage());
            return null;
        }
    }

    private static ModMeta parseForgeToml(String toml, String loader) {
        TomlResult parsed = parseToml(toml);
        if (parsed.mods.isEmpty()) return null;

        ModMeta meta = new ModMeta();
        Map<String, String> first = parsed.mods.get(0);
        meta.setModId(first.getOrDefault("modId", ""));
        if (meta.getModId().isEmpty()) return null;
        meta.setName(first.getOrDefault("displayName", meta.getModId()));
        meta.setVersion(first.getOrDefault("version", ""));
        meta.setDescription(first.getOrDefault("description", ""));
        meta.addLoader(loader);
        if (ModMeta.LOADER_NEOFORGE.equals(loader)) {
            meta.addLoader(ModMeta.LOADER_FORGE);
        }
        String side = first.getOrDefault("side", "").toLowerCase(Locale.ROOT);
        if ("client".equals(side) || "both".equals(side)) meta.setClientSide("required");
        if ("server".equals(side) || "both".equals(side)) meta.setServerSide("required");

        for (List<Map<String, String>> depList : parsed.deps.values()) {
            for (Map<String, String> dep : depList) {
                String depId = dep.getOrDefault("modId", "");
                String type = dep.getOrDefault("type", "required");
                if (depId.isEmpty()) continue;
                if ("minecraft".equals(depId)) {
                    if (!"incompatible".equals(type) && meta.getMinecraftVersionRange().isEmpty()) {
                        meta.setMinecraftVersionRange(dep.getOrDefault("versionRange", ""));
                    }
                } else if ("incompatible".equals(type)) {
                    meta.getIncompatibleWith().add(depId);
                } else if ("required".equals(type)) {
                    if (!"forge".equals(depId) && !"neoforge".equals(depId)) {
                        meta.getRequiredMods().add(depId);
                    }
                } else if ("optional".equals(type)) {
                    if (!"forge".equals(depId) && !"neoforge".equals(depId)) {
                        meta.getOptionalMods().add(depId);
                    }
                }
            }
        }
        return meta;
    }

    private static class TomlResult {
        final List<Map<String, String>> mods = new ArrayList<>();
        final Map<String, List<Map<String, String>>> deps = new LinkedHashMap<>();
    }

    /**
     * Minimaler TOML-Parser für den in mods.toml verwendeten Teil.
     * Verarbeitet Root-Keys, [[mods]] und [[dependencies.<id>]] Tabellen.
     */
    private static TomlResult parseToml(String text) {
        TomlResult result = new TomlResult();
        String section = "";
        Map<String, String> currentDependency = null;

        for (String rawLine : text.split("\\r?\\n")) {
            String line = rawLine.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;

            if (line.startsWith("[[") && line.endsWith("]]")) {
                String tableName = line.substring(2, line.length() - 2).trim();
                section = tableName;
                if (tableName.startsWith("dependencies.")) {
                    currentDependency = new LinkedHashMap<>();
                    String modId = tableName.substring("dependencies.".length()).trim();
                    result.deps.computeIfAbsent(modId, k -> new ArrayList<>()).add(currentDependency);
                } else if ("mods".equals(tableName)) {
                    Map<String, String> mod = new LinkedHashMap<>();
                    result.mods.add(mod);
                    currentDependency = null;
                } else {
                    currentDependency = null;
                }
                continue;
            }

            if (line.startsWith("[") && line.endsWith("]")) {
                section = line.substring(1, line.length() - 1).trim();
                currentDependency = null;
                continue;
            }

            int eq = line.indexOf('=');
            if (eq < 0) continue;
            String key = line.substring(0, eq).trim();
            String value = stripTomlComment(line.substring(eq + 1)).trim();
            value = unquoteToml(value);

            if (currentDependency != null) {
                if ("modId".equals(key) || "type".equals(key) || "versionRange".equals(key) || "ordering".equals(key)) {
                    currentDependency.put(key, value);
                }
            } else if ("mods".equals(section)) {
                if (!result.mods.isEmpty()
                        && ("modId".equals(key) || "version".equals(key) || "displayName".equals(key)
                        || "description".equals(key) || "side".equals(key))) {
                    result.mods.get(result.mods.size() - 1).put(key, value);
                }
            }
        }
        return result;
    }

    private static String unquoteToml(String value) {
        if (value.length() >= 2) {
            char c0 = value.charAt(0);
            char c1 = value.charAt(value.length() - 1);
            if ((c0 == '"' && c1 == '"') || (c0 == '\'' && c1 == '\'')) {
                String inner = value.substring(1, value.length() - 1);
                if (c0 == '"') {
                    inner = inner.replace("\\\"", "\"")
                            .replace("\\\\", "\\")
                            .replace("\\n", "\n")
                            .replace("\\t", "\t");
                }
                value = inner;
            }
        }
        return value.trim();
    }

    private static String stripTomlComment(String value) {
        if (value == null) return "";
        boolean inSingle = false;
        boolean inDouble = false;
        boolean escaped = false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (inDouble) {
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    inDouble = false;
                }
            } else if (inSingle) {
                if (c == '\'') inSingle = false;
            } else if (c == '"') {
                inDouble = true;
            } else if (c == '\'') {
                inSingle = true;
            } else if (c == '#') {
                return value.substring(0, i).trim();
            }
        }
        return value.trim();
    }

    /**
     * Prüft, ob eine Minecraft-Version in einen Versionsbereich passt.
     * Unterstützt "[x]", "[x,y)", "(x,y]", "[x,)", "(,y]", "*" und nackte Versionen.
     */
    public static boolean isVersionInRange(String version, String range) {
        if (range == null || range.trim().isEmpty() || "*".equals(range.trim())) return true;
        if (version == null || version.trim().isEmpty()) return true;
        String r = range.trim();
        if (r.startsWith(">=")) return compareVersions(version, r.substring(2).trim()) >= 0;
        if (r.startsWith("<=")) return compareVersions(version, r.substring(2).trim()) <= 0;
        if (r.startsWith(">")) return compareVersions(version, r.substring(1).trim()) > 0;
        if (r.startsWith("<")) return compareVersions(version, r.substring(1).trim()) < 0;
        if (r.startsWith("=")) return compareVersions(version, r.substring(1).trim()) == 0;
        if (r.startsWith("~")) {
            String base = r.substring(1).trim();
            String[] parts = base.split("\\.");
            if (parts.length < 2) {
                return compareVersions(version, base) >= 0;
            }
            String upper;
            try {
                upper = parts[0] + "." + (Integer.parseInt(parts[1]) + 1);
            } catch (NumberFormatException e) {
                upper = "";
            }
            if (upper.isEmpty()) return compareVersions(version, base) >= 0;
            return compareVersions(version, base) >= 0 && compareVersions(version, upper) < 0;
        }
        if (r.startsWith("[") || r.startsWith("(")) {
            String inner = r.substring(1, r.length() - 1).trim();
            String[] parts = inner.split(",", -1);
            if (parts.length == 1) {
                String exact = parts[0].trim();
                return exact.isEmpty() || compareVersions(version, exact) == 0;
            }
            String low = parts[0].trim();
            String high = parts[1].trim();
            if (!low.isEmpty()) {
                int c = compareVersions(version, low);
                if (c < 0) return false;
                if (c == 0 && r.startsWith("(")) return false;
            }
            if (!high.isEmpty()) {
                int c = compareVersions(version, high);
                if (c > 0) return false;
                if (c == 0 && r.endsWith(")")) return false;
            }
            return true;
        }
        return compareVersions(version, r) == 0;
    }

    public static int compareVersions(String a, String b) {
        if (a.equals(b)) return 0;
        String[] pa = a.split("\\.");
        String[] pb = b.split("\\.");
        int len = Math.max(pa.length, pb.length);
        for (int i = 0; i < len; i++) {
            String sa = i < pa.length ? pa[i] : "0";
            String sb = i < pb.length ? pb[i] : "0";
            int cmp = compareComponent(sa, sb);
            if (cmp != 0) return cmp;
        }
        return 0;
    }

    private static int compareComponent(String a, String b) {
        try {
            return Integer.compare(Integer.parseInt(a), Integer.parseInt(b));
        } catch (NumberFormatException e) {
            return a.compareTo(b);
        }
    }
}
