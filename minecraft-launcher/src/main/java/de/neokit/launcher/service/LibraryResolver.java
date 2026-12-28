package de.neokit.launcher.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.neokit.launcher.config.ConfigManager;
import de.neokit.launcher.framework.ServiceRegistry;
import de.neokit.launcher.utils.DownloadUtils;
import de.neokit.launcher.utils.NeoKitLogger;
import de.neokit.launcher.version_manager.Version;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.JarFile;
import java.util.jar.Manifest;
import java.util.stream.Collectors;

public class LibraryResolver {

    private static final String LIBRARIES_BASE_URL = "https://libraries.minecraft.net/";
    private static final String FORGE_MODS_MARKER = "zz_neokit__";

    private static final String ONECONFIG_WRAPPER_VERSION = "1.0.0-beta17";
    private static final String ONECONFIG_WRAPPER_JAR = "oneconfig-wrapper-launchwrapper-" + ONECONFIG_WRAPPER_VERSION + ".jar";
    private static final String ONECONFIG_WRAPPER_URL = "https://repo.polyfrost.org/releases/cc/polyfrost/oneconfig-wrapper-launchwrapper/"
            + ONECONFIG_WRAPPER_VERSION + "/" + ONECONFIG_WRAPPER_JAR;
    private static final String ONECONFIG_TWEAK_CLASS = "cc.polyfrost.oneconfig.loader.stage0.LaunchWrapperTweaker";

    public LibraryResolver() {
        ServiceRegistry.getInstance().register(LibraryResolver.class, this);
    }

    public void downloadLibraries(Version version, Path mcDir) throws IOException {
        Path versionDir = mcDir.resolve("versions").resolve(version.getId());
        Path versionJsonPath = versionDir.resolve(version.getId() + ".json");
        if (!Files.exists(versionJsonPath)) return;

        Path librariesDir = mcDir.resolve("libraries");
        String osName = System.getProperty("os.name").toLowerCase();
        String osClassifier = osName.contains("win") ? "natives-windows" :
                             osName.contains("mac") ? "natives-osx" :
                             osName.contains("linux") ? "natives-linux" : "";

        int totalLibs = 0;
        int failedLibs = 0;

        try {
            String json = Files.readString(versionJsonPath);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            JsonArray libraries = root.getAsJsonArray("libraries");
            if (libraries == null) return;

            for (JsonElement lib : libraries) {
                JsonObject libObj = lib.getAsJsonObject();

                if (libObj.has("rules")) {
                    if (!evaluateRules(libObj.getAsJsonArray("rules"))) continue;
                }

                String name = libObj.get("name").getAsString();
                String[] parts = name.split(":");
                if (parts.length < 3) continue;

                String group = parts[0].replace('.', '/');
                String artifact = parts[1];
                String ver = parts[2];

                String classifier = parts.length > 3 ? parts[3] : "";
                boolean hasArtifact = libObj.has("downloads") &&
                    libObj.getAsJsonObject("downloads").has("artifact");
                if (hasArtifact || (!libObj.has("natives") && !libObj.has("downloads"))) {
                    totalLibs++;
                    try {
                        downloadArtifact(librariesDir, group, artifact, ver, classifier, libObj);
                    } catch (Exception e) {
                        failedLibs++;
                        NeoKitLogger.warning("Failed to download library " + name + ": " + e.getMessage());
                    }
                }

                if (libObj.has("downloads") && libObj.getAsJsonObject("downloads").has("classifiers")) {
                    JsonObject classifiers = libObj.getAsJsonObject("downloads").getAsJsonObject("classifiers");

                    if (!osClassifier.isEmpty() && classifiers.has(osClassifier)) {
                        totalLibs++;
                        try {
                            downloadClassifier(librariesDir, group, artifact, ver, osClassifier, classifiers.getAsJsonObject(osClassifier));
                        } catch (Exception e) {
                            failedLibs++;
                            NeoKitLogger.warning("Failed to download native " + name + ":" + osClassifier + ": " + e.getMessage());
                        }
                    } else if (!osClassifier.isEmpty()) {
                        String fallback = osName.contains("win") && classifiers.has("natives-windows-64")
                            ? "natives-windows-64" : null;
                        if (fallback != null) {
                            totalLibs++;
                            try {
                                downloadClassifier(librariesDir, group, artifact, ver, fallback, classifiers.getAsJsonObject(fallback));
                            } catch (Exception e) {
                                failedLibs++;
                                NeoKitLogger.warning("Failed to download native " + name + ":" + fallback + ": " + e.getMessage());
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            NeoKitLogger.warning("Failed to parse library list: " + e.getMessage());
        }

        if (failedLibs > 0) {
            NeoKitLogger.warning("Failed to download " + failedLibs + " of " + totalLibs + " libraries. The game may not start correctly.");
        } else if (totalLibs > 0) {
            NeoKitLogger.info("All " + totalLibs + " libraries downloaded successfully");
        }
    }

    /**
     * Prüft, ob alle für die Version deklarierten Libraries lokal vorhanden sind.
     * Gibt die Namen fehlender Libraries zurück.
     */
    public List<String> verifyLibraries(Version version, Path mcDir) {
        List<String> missing = new ArrayList<>();
        Path versionDir = mcDir.resolve("versions").resolve(version.getId());
        Path versionJsonPath = versionDir.resolve(version.getId() + ".json");
        if (!Files.exists(versionJsonPath)) return missing;

        Path librariesDir = mcDir.resolve("libraries");
        try {
            String json = Files.readString(versionJsonPath);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            JsonArray libraries = root.getAsJsonArray("libraries");
            if (libraries == null) return missing;

            for (JsonElement lib : libraries) {
                JsonObject libObj = lib.getAsJsonObject();
                if (libObj.has("rules")) {
                    if (!evaluateRules(libObj.getAsJsonArray("rules"))) continue;
                }
                String name = libObj.get("name").getAsString();
                String[] parts = name.split(":");
                if (parts.length < 3) continue;

                String group = parts[0].replace('.', '/');
                String artifact = parts[1];
                String ver = parts[2];
                String classifier = parts.length > 3 ? parts[3] : "";

                String fileName = artifact + "-" + ver + (classifier.isEmpty() ? "" : "-" + classifier) + ".jar";
                Path libPath = librariesDir.resolve(group).resolve(artifact).resolve(ver).resolve(fileName);
                if (!Files.exists(libPath)) {
                    missing.add(name + (classifier.isEmpty() ? "" : ":" + classifier));
                }
            }
        } catch (Exception e) {
            NeoKitLogger.warning("Failed to verify libraries: " + e.getMessage());
        }
        return missing;
    }

    private void downloadArtifact(Path librariesDir, String group, String artifact, String ver, String classifier, JsonObject libObj) {
        String fileName = artifact + "-" + ver + (classifier.isEmpty() ? "" : "-" + classifier) + ".jar";
        Path libPath = librariesDir.resolve(group).resolve(artifact).resolve(ver).resolve(fileName);
        if (Files.exists(libPath)) return;

        String downloadUrl = null;
        String sha1 = null;
        if (libObj.has("downloads") && libObj.getAsJsonObject("downloads").has("artifact")) {
            JsonObject artifactObj = libObj.getAsJsonObject("downloads").getAsJsonObject("artifact");
            if (artifactObj.has("url")) {
                downloadUrl = artifactObj.get("url").getAsString();
            }
            if (artifactObj.has("sha1")) {
                sha1 = artifactObj.get("sha1").getAsString();
            }
        }
        if (downloadUrl == null || downloadUrl.isEmpty()) {
            String baseUrl = libObj.has("url") ? libObj.get("url").getAsString() : LIBRARIES_BASE_URL;
            downloadUrl = baseUrl + group + '/' + artifact + '/' + ver + '/' + fileName;
        }

        try {
            Files.createDirectories(libPath.getParent());
            NeoKitLogger.info("Downloading library: " + group + ':' + artifact + ':' + ver + (classifier.isEmpty() ? "" : ':' + classifier));
            DownloadUtils.downloadFile(downloadUrl, libPath, null, sha1).join();
        } catch (Exception e) {
            String libName = group + ':' + artifact + ':' + ver + (classifier.isEmpty() ? "" : ':' + classifier);
            NeoKitLogger.warning("Failed to download library " + libName + ": " + e.getMessage());
        }
    }

    private void downloadClassifier(Path librariesDir, String group, String artifact, String ver, String classifier, JsonObject classifierObj) {
        String fileName = artifact + "-" + ver + "-" + classifier + ".jar";
        Path libPath = librariesDir.resolve(group).resolve(artifact).resolve(ver).resolve(fileName);
        if (Files.exists(libPath)) return;

        String downloadUrl = classifierObj.has("url") ? classifierObj.get("url").getAsString() :
                            LIBRARIES_BASE_URL + group + '/' + artifact + '/' + ver + '/' + fileName;
        String sha1 = classifierObj.has("sha1") ? classifierObj.get("sha1").getAsString() : null;

        try {
            Files.createDirectories(libPath.getParent());
            NeoKitLogger.info("Downloading native: " + group + ':' + artifact + ':' + ver + ':' + classifier);
            DownloadUtils.downloadFile(downloadUrl, libPath, null, sha1).join();
        } catch (Exception e) {
            NeoKitLogger.warning("Failed to download native " + classifier + ": " + e.getMessage());
        }
    }

    public boolean evaluateRules(JsonArray rules) {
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
                    String requiredArch = os.get("arch").getAsString();
                    matches = osArch.equals(requiredArch);
                }
            }

            if (ruleObj.has("features")) {
                matches = false;
            }

            lastAction = matches ? "allow".equals(action) : lastAction;
        }
        return lastAction;
    }

    public List<String> buildClasspath(Version version, Path mcDir) throws IOException {
        List<String> classpath = new ArrayList<>();
        Path librariesDir = mcDir.resolve("libraries");
        Path versionDir = mcDir.resolve("versions").resolve(version.getId());
        Path clientJar = versionDir.resolve(version.getId() + ".jar");

        if (Files.exists(clientJar)) {
            classpath.add(clientJar.toAbsolutePath().toString());
        }

        Path versionJsonPath = versionDir.resolve(version.getId() + ".json");
        if (!Files.exists(versionJsonPath)) return classpath;

        String json = Files.readString(versionJsonPath);
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        JsonArray libraries = root.getAsJsonArray("libraries");
        if (libraries == null) return classpath;

        for (JsonElement lib : libraries) {
            JsonObject libObj = lib.getAsJsonObject();
            String name = libObj.get("name").getAsString();
            String[] parts = name.split(":");
            if (parts.length < 3) continue;

            String group = parts[0].replace('.', '/');
            String artifact = parts[1];
            String ver = parts[2];
            String classifier = parts.length > 3 ? parts[3] : "";
            String fileName = artifact + "-" + ver + (classifier.isEmpty() ? "" : "-" + classifier) + ".jar";
            Path libPath = librariesDir.resolve(group).resolve(artifact).resolve(ver).resolve(fileName);

            if (Files.exists(libPath)) {
                classpath.add(libPath.toAbsolutePath().toString());
            } else if (libObj.has("url")) {
                String url = libObj.get("url").getAsString();
                NeoKitLogger.warning("Library not found locally: " + name + " (url: " + url + ")");
            }
        }
        return classpath;
    }

    public boolean addModsToClasspath(Path modsDir, List<String> classpath) {
        if (!Files.exists(modsDir) || !Files.isDirectory(modsDir)) return false;
        List<String> modJars = new ArrayList<>();
        try (var stream = Files.list(modsDir)) {
            stream.filter(p -> p.toString().endsWith(".jar"))
                  .sorted()
                  .forEach(p -> modJars.add(p.toAbsolutePath().toString()));
        } catch (IOException e) {
            NeoKitLogger.warning("Failed to scan mods directory: " + modsDir + " - " + e.getMessage());
        }

        boolean needsOneConfig = false;
        for (String modJar : modJars) {
            if (needsOneConfigWrapper(Path.of(modJar))) {
                needsOneConfig = true;
                break;
            }
        }
        if (needsOneConfig) {
            ensureOneConfigWrapper(modsDir, classpath);
        }

        classpath.addAll(modJars);
        return needsOneConfig;
    }

    public String getOneConfigTweakClass() {
        return ONECONFIG_TWEAK_CLASS;
    }

    public void syncForgeVersionMods(Path versionModsDir, Path mcDir, String versionId) {
        Path globalMods = mcDir.resolve("mods");
        String marker = FORGE_MODS_MARKER + sanitizeVersionId(versionId) + "__";
        cleanupForgeVersionMods(mcDir);
        if (!Files.isDirectory(versionModsDir)) return;
        try {
            Files.createDirectories(globalMods);
            List<Path> jars;
            try (var stream = Files.list(versionModsDir)) {
                jars = stream.filter(p -> p.toString().endsWith(".jar")).collect(Collectors.toList());
            }
            if (jars.isEmpty()) return;
            for (Path jar : jars) {
                Path dest = globalMods.resolve(marker + jar.getFileName().toString());
                Files.copy(jar, dest, StandardCopyOption.REPLACE_EXISTING);
            }
            NeoKitLogger.info("Merged " + jars.size() + " version mods into global mods folder for Forge: " + versionModsDir);
        } catch (Exception e) {
            NeoKitLogger.warning("Failed to merge version mods for Forge: " + e.getMessage());
        }
    }

    public void cleanupForgeVersionMods(Path mcDir) {
        Path globalMods = mcDir.resolve("mods");
        if (!Files.isDirectory(globalMods)) return;
        try (var stream = Files.list(globalMods)) {
            for (Path p : stream.filter(f -> f.getFileName().toString().startsWith(FORGE_MODS_MARKER)).collect(Collectors.toList())) {
                try {
                    Files.deleteIfExists(p);
                } catch (Exception ignored) {
                }
            }
        } catch (Exception e) {
            NeoKitLogger.warning("Failed to clean merged Forge mods: " + e.getMessage());
        }
    }

    private static String sanitizeVersionId(String id) {
        return id.replaceAll("[^A-Za-z0-9._-]", "_");
    }

    private static boolean needsOneConfigWrapper(Path jarPath) {
        try (JarFile jar = new JarFile(jarPath.toFile())) {
            Manifest manifest = jar.getManifest();
            if (manifest == null) return false;
            String tweakClass = manifest.getMainAttributes().getValue("TweakClass");
            if (tweakClass != null && tweakClass.contains("polyfrost.oneconfig")) return true;
            String classPath = manifest.getMainAttributes().getValue("Class-Path");
            return classPath != null && classPath.contains("oneconfig-wrapper");
        } catch (IOException e) {
            NeoKitLogger.warning("Failed to read mod manifest: " + jarPath + " - " + e.getMessage());
            return false;
        }
    }

    private static void ensureOneConfigWrapper(Path modsDir, List<String> classpath) {
        Path wrapper = modsDir.resolve(ONECONFIG_WRAPPER_JAR);
        boolean missing = false;
        try {
            missing = !Files.exists(wrapper) || Files.size(wrapper) == 0;
        } catch (IOException e) {
            missing = true;
        }
        if (missing) {
            try {
                Files.createDirectories(modsDir);
                NeoKitLogger.info("Downloading OneConfig wrapper: " + ONECONFIG_WRAPPER_JAR);
                DownloadUtils.downloadFile(ONECONFIG_WRAPPER_URL, wrapper).join();
            } catch (Exception e) {
                NeoKitLogger.warning("Failed to download OneConfig wrapper: " + e.getMessage());
            }
        }
        if (Files.exists(wrapper)) {
            classpath.add(wrapper.toAbsolutePath().toString());
        }
    }
}
