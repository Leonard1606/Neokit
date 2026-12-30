package de.neokit.launcher.launcher_core;

import de.neokit.launcher.config.ConfigManager;
import de.neokit.launcher.framework.ServiceRegistry;
import de.neokit.launcher.loader.LoaderManager;
import de.neokit.launcher.optifine.OptifineManager;
import de.neokit.launcher.service.*;
import de.neokit.launcher.ui.ErrorDialog;
import de.neokit.launcher.utils.NeoKitLogger;
import de.neokit.launcher.utils.PlatformPaths;
import de.neokit.launcher.utils.ShutdownManager;
import de.neokit.launcher.version_manager.Version;
import de.neokit.launcher.version_manager.VersionManager;

import javax.swing.*;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class GameLauncher {
    private static final long OUTPUT_DRAIN_TIMEOUT_MS = 2000;
    private static final long OUTPUT_CLOSE_TIMEOUT_MS = 1000;

    private static final VersionFileService versionFile = ServiceRegistry.getInstance().get(VersionFileService.class);
    private static final LibraryResolver libraryResolver = ServiceRegistry.getInstance().get(LibraryResolver.class);
    private static final AssetDownloader assetDownloader = ServiceRegistry.getInstance().get(AssetDownloader.class);
    private static final NativeExtractor nativeExtractor = ServiceRegistry.getInstance().get(NativeExtractor.class);
    private static final GameProcessBuilder processBuilder = ServiceRegistry.getInstance().get(GameProcessBuilder.class);

    public static CompletableFuture<Void> launchMinecraft(String versionId, String javaPath, Object parent, String authMode) {
        Path minecraftDir = Paths.get(ConfigManager.getMinecraftDirectory()).toAbsolutePath().normalize();

        ConfigManager.setLastVersion(versionId);
        ConfigManager.syncLauncherProfiles();

        return CompletableFuture.supplyAsync(() -> {
            try {
                NeoKitLogger.info("Preparing launch for version: " + versionId);

                String resolvedJavaPath = JavaRuntimeManager.resolveJavaPath(javaPath, versionId, minecraftDir);
                NeoKitLogger.info("Using Java for launch: " + resolvedJavaPath);

                String launchVersion = OfflineSkinSupport.prepareForLaunch(
                        versionId, authMode, minecraftDir, ConfigManager.isOfflineSkinEnabled());
                if (!launchVersion.equals(versionId)) {
                    ConfigManager.setLastVersion(launchVersion);
                    ConfigManager.syncLauncherProfiles();
                    NeoKitLogger.info("Launching offline skin-enabled profile: " + launchVersion);
                }

                if (launchVersion.endsWith("-OptiFine")) {
                    NeoKitLogger.info("Launching existing OptiFine version: " + launchVersion);
                    String optifineBase = launchVersion.substring(0, launchVersion.length() - "-OptiFine".length());
                    try {
                        launchVersion = OptifineManager.prepareOptifineVersion(optifineBase, minecraftDir);
                        VersionManager.registerOptifineVersion(launchVersion, optifineBase);
                    } catch (Exception e) {
                        NeoKitLogger.warning("Failed to refresh OptiFine version profile: " + e.getMessage());
                    }
                    ConfigManager.setLastVersion(launchVersion);
                    ConfigManager.syncLauncherProfiles();
                    launchWithVersion(launchVersion, resolvedJavaPath, authMode, minecraftDir, parent);
                    return null;
                }

                if (LoaderManager.isLoaderVersion(launchVersion, minecraftDir)) {
                    NeoKitLogger.info("Loader version detected, skipping OptiFine handling: " + launchVersion);
                    String loaderBase = LoaderManager.getBaseVersionFromLoaderVersion(launchVersion);
                    String loaderName = LoaderManager.getLoaderNameFromVersion(launchVersion);
                    if (loaderName != null && loaderBase != null) {
                        try {
                            launchVersion = LoaderManager.prepareLoaderVersion(loaderBase, loaderName, minecraftDir);
                        } catch (Exception e) {
                            NeoKitLogger.warning("Failed to refresh loader version profile: " + e.getMessage());
                        }
                    }
                    handleNormalLaunch(launchVersion, resolvedJavaPath, authMode, minecraftDir, parent);
                    return null;
                }

                if (ConfigManager.isOptifineEnabled()) {
                    handleOptifineLaunch(launchVersion, resolvedJavaPath, parent, authMode, minecraftDir);
                    return null;
                }

                handleNormalLaunch(launchVersion, resolvedJavaPath, authMode, minecraftDir, parent);

            } catch (Exception e) {
                NeoKitLogger.error("Failed to launch Minecraft", e);
                CrashLogAnalyzer.writeStatus(minecraftDir.resolve("versions").resolve(versionId),
                        "error", "Launch failed: " + e.getMessage(), -1);
                if (parent instanceof JFrame frame) {
                    SwingUtilities.invokeLater(() ->
                        ErrorDialog.show(frame,
                                "Launch Error",
                                "Launch failed:\n" + e.getMessage())
                    );
                }
            }
            return null;
        }, ShutdownManager.getInstance().getExecutorService());
    }

    private static void handleOptifineLaunch(String versionId, String javaPath, Object parent, String authMode, Path minecraftDir) throws Exception {
        String optifineVersionId = versionId + "-OptiFine";
        Path optifineVersionDir = minecraftDir.resolve("versions").resolve(optifineVersionId);

        if (Files.exists(optifineVersionDir)) {
            try {
                String prepared = OptifineManager.prepareOptifineVersion(versionId, minecraftDir);
                NeoKitLogger.info("OptiFine version already exists: " + optifineVersionId + ", redirecting");
                VersionManager.registerOptifineVersion(prepared, versionId);
                if (parent instanceof JFrame frame) {
                    SwingUtilities.invokeLater(() ->
                        JOptionPane.showMessageDialog(frame,
                            "OptiFine version \"" + optifineVersionId + "\" already exists.\nLaunching it instead.",
                            "OptiFine Redirect",
                            JOptionPane.INFORMATION_MESSAGE)
                    );
                }
                ConfigManager.setLastVersion(prepared);
                ConfigManager.syncLauncherProfiles();
                launchWithVersion(prepared, javaPath, authMode, minecraftDir, parent);
                return;
            } catch (Exception e) {
                NeoKitLogger.warning("Existing OptiFine version invalid, regenerating: " + e.getMessage());
                VersionManager.removeCustomVersion(optifineVersionId);
            }
        }

        NeoKitLogger.info("Downloading base version files for " + versionId);
        Version baseVersion = VersionManager.findVersion(versionId)
            .orElseThrow(() -> new IllegalStateException("Version not found: " + versionId));
        VersionManager.enrichFromManifest(baseVersion);
        Path baseVersionDir = minecraftDir.resolve("versions").resolve(versionId);
        Path baseClientJar = baseVersionDir.resolve(versionId + ".jar");
        Path baseVersionJsonPath = baseVersionDir.resolve(versionId + ".json");

        if (!Files.exists(baseVersionJsonPath)) {
            if (baseVersion.getUrl() != null && !baseVersion.getUrl().isEmpty()) {
                versionFile.downloadVersionJson(baseVersion, baseVersionDir, baseVersionJsonPath);
            } else {
                throw new IllegalStateException("No version JSON found for: " + versionId);
            }
        }
        if (!Files.exists(baseClientJar)) {
            versionFile.downloadClientJar(baseVersion, baseVersionDir, baseClientJar, baseVersionJsonPath);
        }

        NeoKitLogger.info("Creating new OptiFine version for " + versionId);
        String preparedId = OptifineManager.prepareOptifineVersion(versionId, minecraftDir);
        VersionManager.registerOptifineVersion(preparedId, versionId);
        ConfigManager.setLastVersion(preparedId);
        ConfigManager.syncLauncherProfiles();
        launchWithVersion(preparedId, javaPath, authMode, minecraftDir, parent);
    }

    private static void handleNormalLaunch(String versionId, String javaPath, String authMode, Path minecraftDir, Object parent) throws Exception {
        Version version = VersionManager.findVersion(versionId)
            .orElseThrow(() -> new IllegalStateException("Version not found: " + versionId));

        Path versionDir = minecraftDir.resolve("versions").resolve(versionId);
        Path clientJar = versionDir.resolve(versionId + ".jar");
        Path versionJsonPath = versionDir.resolve(versionId + ".json");

        VersionManager.enrichFromManifest(version);

        if (!Files.exists(versionJsonPath)) {
            if (version.getUrl() != null && !version.getUrl().isEmpty()) {
                NeoKitLogger.info("Downloading version JSON for " + versionId);
                versionFile.downloadVersionJson(version, versionDir, versionJsonPath);
            } else {
                throw new IllegalStateException("No version JSON found for: " + versionId);
            }
        }

        if (!Files.exists(clientJar)) {
            NeoKitLogger.info("Downloading client jar for " + versionId);
            versionFile.downloadClientJar(version, versionDir, clientJar, versionJsonPath);
        }

        NeoKitLogger.info("Checking libraries for " + versionId);
        libraryResolver.downloadLibraries(version, minecraftDir);

        NeoKitLogger.info("Checking assets for " + versionId);
        assetDownloader.downloadAssets(version, minecraftDir);

        Path nativesDir = minecraftDir.resolve("versions").resolve(versionId).resolve("natives");
        nativeExtractor.extractNatives(version, minecraftDir, nativesDir);

        ProcessBuilder pb = processBuilder.build(version, minecraftDir, javaPath, List.of(), versionId, authMode);

        NeoKitLogger.info("Launching Minecraft " + versionId);

        Process process = pb.start();
        try {
            runGameProcess(versionId, process, parent, minecraftDir);
        } finally {
            libraryResolver.cleanupForgeVersionMods(minecraftDir);
        }
    }

    private static void launchWithVersion(String versionId, String javaPath, String authMode, Path minecraftDir, Object parent) throws Exception {
        Version version = VersionManager.findVersion(versionId)
            .orElseThrow(() -> new IllegalStateException("Version not found: " + versionId));

        Path versionDir = minecraftDir.resolve("versions").resolve(versionId);
        Path versionJsonPath = versionDir.resolve(versionId + ".json");
        if (!Files.exists(versionJsonPath)) {
            throw new IllegalStateException("OptiFine version JSON not found: " + versionJsonPath);
        }

        NeoKitLogger.info("Checking libraries for " + versionId);
        libraryResolver.downloadLibraries(version, minecraftDir);

        NeoKitLogger.info("Checking assets for " + versionId);
        assetDownloader.downloadAssets(version, minecraftDir);

        Path nativesDir = versionDir.resolve("natives");
        nativeExtractor.extractNatives(version, minecraftDir, nativesDir);

        boolean isOptifine = versionId.contains("-OptiFine");
        List<String> optifineJvmArgs = isOptifine ? List.of("-Doptifine=true") : List.of();

        ProcessBuilder pb = processBuilder.build(version, minecraftDir, javaPath, optifineJvmArgs, versionId, authMode);

        NeoKitLogger.info("Launching Minecraft " + versionId);
        Process process = pb.start();
        try {
            runGameProcess(versionId, process, parent, minecraftDir);
        } finally {
            libraryResolver.cleanupForgeVersionMods(minecraftDir);
        }
    }

    private static void runGameProcess(String versionId, Process process, Object parent, Path minecraftDir) throws InterruptedException {
        Thread outputReader = null;
        if (PlatformPaths.isLinux()) {
            outputReader = new Thread(() -> {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        NeoKitLogger.info("[Minecraft " + versionId + "] " + line);
                    }
                } catch (IOException e) {
                    if (process.isAlive()) {
                        NeoKitLogger.error("Failed to read Minecraft output for " + versionId, e);
                    } else {
                        NeoKitLogger.debug("Minecraft output stream closed for " + versionId);
                    }
                }
            }, "neokit-game-output");
            outputReader.setDaemon(true);
            outputReader.start();
        }

        int exitCode = process.waitFor();
        if (outputReader != null) {
            outputReader.join(OUTPUT_DRAIN_TIMEOUT_MS);
            if (outputReader.isAlive()) {
                NeoKitLogger.warning("Minecraft output stream did not close after process exit; closing it.");
                try {
                    process.getInputStream().close();
                } catch (IOException e) {
                    NeoKitLogger.warning("Failed to close Minecraft output stream: " + e.getMessage());
                }
                outputReader.join(OUTPUT_CLOSE_TIMEOUT_MS);
                if (outputReader.isAlive()) {
                    NeoKitLogger.warning("Minecraft output reader did not stop after the stream was closed.");
                }
            }
        }
        NeoKitLogger.info("Minecraft exited with code: " + exitCode);
        Path versionDir = minecraftDir.resolve("versions").resolve(versionId);
        if (exitCode == 0) {
            CrashLogAnalyzer.writeStatus(versionDir, "ok", "", 0);
            return;
        }

        CrashLogAnalyzer.LaunchDiagnosis diag = CrashLogAnalyzer.analyze(minecraftDir, versionId);
        CrashLogAnalyzer.writeStatus(versionDir, "error", diag.crashed ? diag.summary : "exit code " + exitCode, exitCode);

        if (parent instanceof JFrame frame) {
            SwingUtilities.invokeLater(() -> {
                StringBuilder msg = new StringBuilder();
                msg.append("Minecraft wurde mit Fehlercode ").append(exitCode).append(" beendet.");
                if (diag.crashed) {
                    msg.append("\n\nCrash erkannt:\n").append(diag.summary);
                    if (!diag.likelyMods.isEmpty()) {
                        msg.append("\n\nMögliche Mod-Probleme:");
                        for (String m : diag.likelyMods) {
                            msg.append("\n - ").append(m);
                        }
                    }
                }
                ErrorDialog.show(frame, "Minecraft Crash", msg.toString());
            });
        }
    }
}