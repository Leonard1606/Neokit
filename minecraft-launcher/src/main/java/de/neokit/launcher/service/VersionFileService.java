package de.neokit.launcher.service;

import de.neokit.launcher.framework.ServiceRegistry;
import de.neokit.launcher.utils.DownloadUtils;
import de.neokit.launcher.utils.NeoKitLogger;
import de.neokit.launcher.version_manager.Version;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import java.io.InputStream;

public class VersionFileService {

    public VersionFileService() {
        ServiceRegistry.getInstance().register(VersionFileService.class, this);
    }

    public void downloadVersionJson(Version version, Path versionDir, Path versionJsonPath) throws IOException {
        String url = version.getUrl();
        if (url == null || url.isEmpty()) {
            throw new IllegalStateException("No download URL for version: " + version.getId());
        }

        try {
            Files.createDirectories(versionDir);
            DownloadUtils.downloadFile(url, versionJsonPath).join();
            NeoKitLogger.info("Downloaded version JSON for " + version.getId());
        } catch (Exception e) {
            Throwable cause = e instanceof java.util.concurrent.CompletionException && e.getCause() != null
                    ? e.getCause() : e;
            throw new IOException("Failed to download version JSON for " + version.getId() + ": "
                    + cause.getMessage(), cause);
        }
    }

    public void downloadClientJar(Version version, Path versionDir, Path clientJar, Path versionJsonPath) throws IOException {
        try {
            String json = Files.readString(versionJsonPath);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            JsonObject downloads = root.getAsJsonObject("downloads");
            if (downloads == null || !downloads.has("client")) {
                throw new IllegalStateException("No client download info in version JSON for: " + version.getId());
            }
            String downloadUrl = downloads.getAsJsonObject("client").get("url").getAsString();

            Files.createDirectories(versionDir);
            NeoKitLogger.info("Downloading client jar: " + downloadUrl);
            DownloadUtils.downloadFile(downloadUrl, clientJar).join();
            NeoKitLogger.info("Downloaded client jar for " + version.getId());
        } catch (Exception e) {
            throw new IOException("Download failed", e);
        }
    }

    public JsonObject readVersionJson(Path versionDir) {
        Path jsonPath = versionDir.resolve(versionDir.getFileName() + ".json");
        if (!Files.exists(jsonPath)) return null;
        try {
            return JsonParser.parseString(Files.readString(jsonPath)).getAsJsonObject();
        } catch (Exception e) {
            return null;
        }
    }

    public String getMainClass(Version version, Path versionDir) throws IOException {
        Path versionJsonPath = versionDir.resolve(version.getId() + ".json");
        if (!Files.exists(versionJsonPath)) return "net.minecraft.client.main.Main";

        String json = Files.readString(versionJsonPath);
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        return root.has("mainClass") ? root.get("mainClass").getAsString() : "net.minecraft.client.main.Main";
    }

    public String getAssetIndex(Version version, java.nio.file.Path mcDir) {
        Path versionDir = mcDir.resolve("versions").resolve(version.getId());
        Path versionJsonPath = versionDir.resolve(version.getId() + ".json");
        if (!Files.exists(versionJsonPath)) return version.getId();

        try {
            String json = Files.readString(versionJsonPath);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            if (root.has("assetIndex") && root.getAsJsonObject("assetIndex").has("id")) {
                return root.getAsJsonObject("assetIndex").get("id").getAsString();
            }
        } catch (Exception e) {
            NeoKitLogger.warning("Failed to read asset index: " + e.getMessage());
        }
        return version.getId();
    }

    public String extractPatcherJAR() {
        try {
            Path tempJar = Files.createTempFile("neokit-patcher-", ".jar");
            String[] classResources = {
                "/de/neokit/launcher/optifine/LaunchWrapperPatcher.class",
                "/de/neokit/launcher/optifine/LaunchWrapperPatcher$1.class"
            };
            try (java.util.jar.JarOutputStream jos = new java.util.jar.JarOutputStream(Files.newOutputStream(tempJar))) {
                for (String classResource : classResources) {
                    try (InputStream is = getClass().getResourceAsStream(classResource)) {
                        if (is == null) continue;
                        byte[] classBytes = is.readAllBytes();
                        String entryName = classResource.substring(1);
                        jos.putNextEntry(new java.util.zip.ZipEntry(entryName));
                        jos.write(classBytes);
                        jos.closeEntry();
                    }
                }
            }
            return tempJar.toAbsolutePath().toString();
        } catch (Exception e) {
            NeoKitLogger.warning("Failed to extract LaunchWrapperPatcher JAR: " + e.getMessage());
            return null;
        }
    }

    public int detectJavaVersion(String javaPath) {
        try {
            String javaExePath = javaPath.replace("javaw.exe", "java.exe");
            ProcessBuilder pb = new ProcessBuilder(javaExePath, "-version");
            pb.redirectErrorStream(true);
            Process p = pb.start();
            String output = new String(p.getInputStream().readAllBytes());
            p.waitFor();

            java.util.regex.Matcher m = java.util.regex.Pattern.compile("version \"(\\d+)(?:\\.(\\d+))?").matcher(output);
            if (m.find()) {
                int major = Integer.parseInt(m.group(1));
                if (major == 1 && m.group(2) != null) {
                    major = Integer.parseInt(m.group(2));
                }
                NeoKitLogger.info("Detected Java version: " + major);
                return major;
            }
        } catch (Exception e) {
            NeoKitLogger.warning("Failed to detect Java version: " + e.getMessage());
        }
        return 21;
    }
}
