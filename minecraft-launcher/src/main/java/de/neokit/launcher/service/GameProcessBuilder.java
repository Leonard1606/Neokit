package de.neokit.launcher.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.neokit.launcher.config.ConfigManager;
import de.neokit.launcher.framework.ServiceRegistry;
import de.neokit.launcher.utils.DownloadUtils;
import de.neokit.launcher.utils.NeoKitLogger;
import de.neokit.launcher.utils.PlatformPaths;
import de.neokit.launcher.utils.StringUtils;
import de.neokit.launcher.version_manager.Version;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GameProcessBuilder {

    private final VersionFileService versionFileService;
    private final LibraryResolver libraryResolver;

    public GameProcessBuilder() {
        this.versionFileService = ServiceRegistry.getInstance().get(VersionFileService.class);
        this.libraryResolver = ServiceRegistry.getInstance().get(LibraryResolver.class);
        ServiceRegistry.getInstance().register(GameProcessBuilder.class, this);
    }

    public ProcessBuilder build(Version version, Path mcDir, String javaPath, List<String> optifineJvmArgs, String versionId, String authMode) throws IOException {
        Path versionDir = mcDir.resolve("versions").resolve(version.getId());
        Path nativesDir = versionDir.resolve("natives");

        List<String> classpath = libraryResolver.buildClasspath(version, mcDir);

        List<String> missingLibs = libraryResolver.verifyLibraries(version, mcDir);
        if (!missingLibs.isEmpty()) {
            NeoKitLogger.warning("Fehlende Libraries für " + versionId + ": " + String.join(", ", missingLibs));
        }

        String mainClass = versionFileService.getMainClass(version, versionDir);
        boolean isForge13 = mainClass != null && mainClass.contains("modlauncher");
        boolean isLaunchwrapper = mainClass != null && mainClass.contains("launchwrapper.Launch");

        Path globalMods = mcDir.resolve("mods");
        boolean needsOneConfig = libraryResolver.addModsToClasspath(globalMods, classpath);
        Path versionMods = mcDir.resolve("versions").resolve(version.getId()).resolve("mods");
        if (isForge13) {
            libraryResolver.syncForgeVersionMods(versionMods, mcDir, versionId);
        } else {
            needsOneConfig |= libraryResolver.addModsToClasspath(versionMods, classpath);
        }
        if (version.getId().endsWith("-OptiFine") && !isForge13) {
            String baseId = version.getId().substring(0, version.getId().length() - "-OptiFine".length());
            Path baseMods = mcDir.resolve("versions").resolve(baseId).resolve("mods");
            needsOneConfig |= libraryResolver.addModsToClasspath(baseMods, classpath);
            NeoKitLogger.info("Added base version mods for OptiFine: " + baseMods);
        }

        de.neokit.launcher.loader.LoaderManager.appendLoaderLibraries(classpath, versionId, mcDir);

        if (optifineJvmArgs != null && !optifineJvmArgs.isEmpty()) {
            String patcherJar = versionFileService.extractPatcherJAR();
            if (patcherJar != null) {
                classpath.add(0, patcherJar);
            }
        }

        boolean oneConfigTweak = needsOneConfig && isLaunchwrapper;
        JsonObject versionJson = versionFileService.readVersionJson(versionDir);
        List<String> gameArgs = buildGameArgs(versionJson, versionId, authMode, mcDir, version, oneConfigTweak);
        List<String> jvmArgs = buildJvmArgs(versionJson, javaPath, nativesDir, classpath, mainClass, versionDir, optifineJvmArgs != null ? optifineJvmArgs : List.of());

        List<String> fullCommand = new ArrayList<>(jvmArgs);
        fullCommand.addAll(gameArgs);

        ProcessBuilder pb = new ProcessBuilder(fullCommand);
        pb.directory(mcDir.toFile());

        Path logFile = mcDir.resolve("logs").resolve("neokit-launcher-" + versionId + "-" + System.currentTimeMillis() + ".log");
        Files.createDirectories(logFile.getParent());
        if (PlatformPaths.isLinux()) {
            pb.redirectErrorStream(true);
        } else {
            pb.redirectOutput(logFile.toFile());
            pb.redirectError(logFile.toFile());
        }

        return pb;
    }

    private List<String> buildJvmArgs(JsonObject versionJson, String javaPath, Path nativesDir, List<String> classpath, String mainClass, Path versionDir, List<String> optifineJvmArgs) {
        List<String> args = new ArrayList<>();
        args.add(javaPath);

        int maxRam = ConfigManager.getMaxRam();
        int minRam = ConfigManager.getMinRam();
        if (maxRam <= 0) maxRam = 2;
        if (minRam <= 0) minRam = 1;

        int javaVersion = versionFileService.detectJavaVersion(javaPath);

        args.add("-Xmx" + maxRam + "G");
        args.add("-Xms" + minRam + "G");

        if (versionJson != null && versionJson.has("arguments") && versionJson.getAsJsonObject("arguments").has("jvm")) {
            Map<String, String> vars = new HashMap<>();
            vars.put("natives_directory", nativesDir.toAbsolutePath().toString());
            vars.put("launcher_name", "NeoKitLauncher");
            vars.put("launcher_version", "1.0.0");

            List<String> jvmEntries = processArgumentsArray(versionJson.getAsJsonObject("arguments").getAsJsonArray("jvm"), vars);
            jvmEntries.removeIf(e -> {
                if (javaVersion < 23 && e.equals("--sun-misc-unsafe-memory-access=allow")) return true;
                if (javaVersion < 21 && e.equals("--enable-native-access=ALL-UNNAMED")) return true;
                if (e.startsWith("-Xmx") || e.startsWith("-Xms") || e.startsWith("-Xmn")) return true;
                if (e.startsWith("-Djava.library.path=")) return true;
                return false;
            });
            boolean cpAdded = false;
            for (String entry : jvmEntries) {
                if (entry.equals("${classpath}")) {
                    if (!args.isEmpty() && args.get(args.size() - 1).equals("-cp")) {
                        args.remove(args.size() - 1);
                    }
                    args.add("-cp");
                    args.add(String.join(File.pathSeparator, classpath));
                    cpAdded = true;
                } else {
                    args.add(entry);
                }
            }
            if (!cpAdded) {
                args.add("-cp");
                args.add(String.join(File.pathSeparator, classpath));
            }

            appendJvmAccessFlags(args, javaVersion);
        } else {
            appendJvmAccessFlags(args, javaVersion);
            args.add("-cp");
            args.add(String.join(File.pathSeparator, classpath));
        }

        boolean hasLibraryPath = false;
        for (String arg : args) {
            if (arg.startsWith("-Djava.library.path=")) {
                hasLibraryPath = true;
                break;
            }
        }
        if (!hasLibraryPath) {
            args.add("-Djava.library.path=" + nativesDir.toAbsolutePath());
        }

        appendProxyArgs(args);

        Path versionModsDir = versionDir.resolve("mods");
        boolean isFabric = mainClass != null && mainClass.toLowerCase().contains("fabric");
        boolean isQuilt = mainClass != null && mainClass.toLowerCase().contains("quilt");
        if ((isFabric || isQuilt) && Files.isDirectory(versionModsDir)) {
            try (var stream = Files.list(versionModsDir)) {
                if (stream.anyMatch(p -> p.toString().endsWith(".jar"))) {
                    args.add("-Dfabric.addMods=" + versionModsDir.toAbsolutePath());
                    if (isQuilt) {
                        args.add("-Dquilt.addMods=" + versionModsDir.toAbsolutePath());
                    }
                    NeoKitLogger.info("Added version-specific mods for loader: " + versionModsDir);
                }
            } catch (IOException e) {
                NeoKitLogger.warning("Failed to scan version mods directory: " + e.getMessage());
            }
        }

        String customArgs = ConfigManager.getJVMArgs();
        if (customArgs != null && !customArgs.trim().isEmpty()) {
            List<String> rawCustomArgs = new ArrayList<>();
            for (String arg : customArgs.trim().split("\\s+")) {
                if (!arg.isEmpty()) {
                    rawCustomArgs.add(arg);
                }
            }
            args.addAll(sanitizeJvmArgs(rawCustomArgs, javaVersion));
        }

        if (versionJson != null && versionJson.has("logging") && versionJson.getAsJsonObject("logging").has("client")) {
            JsonObject loggingClient = versionJson.getAsJsonObject("logging").getAsJsonObject("client");
            if (loggingClient.has("argument")) {
                String logArg = loggingClient.get("argument").getAsString();
                if (loggingClient.has("file")) {
                    JsonObject logFile = loggingClient.getAsJsonObject("file");
                    if (logFile.has("id")) {
                        String logFileName = logFile.get("id").getAsString();
                        Path logConfigsDir = Paths.get(ConfigManager.getMinecraftDirectory()).resolve("assets").resolve("log_configs");
                        Path logConfigPath = logConfigsDir.resolve(logFileName);
                        if (!Files.exists(logConfigPath)) {
                            logConfigPath = versionDir.resolve(logFileName);
                        }
                        if (!Files.exists(logConfigPath)) {
                            try {
                                if (logFile.has("url")) {
                                    String url = logFile.get("url").getAsString();
                                    Files.createDirectories(logConfigsDir);
                                    logConfigPath = logConfigsDir.resolve(logFileName);
                                    NeoKitLogger.info("Downloading log config: " + logFileName);
                                    DownloadUtils.downloadFile(url, logConfigPath).join();
                                    NeoKitLogger.info("Downloaded log config: " + logFileName);
                                }
                            } catch (Exception e) {
                                NeoKitLogger.warning("Failed to download log config: " + e.getMessage());
                            }
                        }
                        if (Files.exists(logConfigPath)) {
                            logArg = logArg.replace("${path}", logConfigPath.toAbsolutePath().toString());
                            args.add(logArg);
                        } else {
                            NeoKitLogger.warning("Log config not found, skipping: " + logFileName);
                        }
                    }
                } else {
                    args.add(logArg);
                }
            }
        }

        args.add(mainClass);

        if (!optifineJvmArgs.isEmpty()) {
            int mainClassIdx = args.size() - 1;
            args.addAll(mainClassIdx, optifineJvmArgs);
        }
        return args;
    }

    private void appendJvmAccessFlags(List<String> args, int javaVersion) {
        if (javaVersion >= 9) {
            args.add("--add-modules"); args.add("jdk.zipfs");
            args.add("--add-opens"); args.add("java.base/java.lang=ALL-UNNAMED");
            args.add("--add-opens"); args.add("java.base/java.lang.reflect=ALL-UNNAMED");
            args.add("--add-opens"); args.add("java.base/java.lang.invoke=ALL-UNNAMED");
            args.add("--add-opens"); args.add("java.base/java.util=ALL-UNNAMED");
            args.add("--add-opens"); args.add("java.base/java.text=ALL-UNNAMED");
            args.add("--add-opens"); args.add("java.base/java.nio=ALL-UNNAMED");
            args.add("--add-opens"); args.add("java.base/sun.nio.ch=ALL-UNNAMED");
            args.add("--add-opens"); args.add("java.base/sun.misc=ALL-UNNAMED");
            args.add("--add-opens"); args.add("java.base/java.io=ALL-UNNAMED");
            args.add("--add-opens"); args.add("java.base/java.net=ALL-UNNAMED");
            args.add("--add-opens"); args.add("java.base/java.security=ALL-UNNAMED");
            args.add("--add-opens"); args.add("java.base/jdk.internal.loader=ALL-UNNAMED");
            args.add("--add-exports"); args.add("java.base/sun.security.util=ALL-UNNAMED");
            args.add("--add-opens"); args.add("java.desktop/com.sun.awt=ALL-UNNAMED");
        }
        if (javaVersion >= 21) {
            args.add("--enable-native-access=ALL-UNNAMED");
        }
        if (javaVersion >= 23) {
            args.add("--sun-misc-unsafe-memory-access=allow");
        }
    }

    private void appendProxyArgs(List<String> args) {
        if (!ConfigManager.isProxyEnabled()) return;
        String host = ConfigManager.getProxyHost();
        if (host == null || host.isEmpty()) return;
        int port = ConfigManager.getProxyPort();
        addSystemProperty(args, "-Dhttp.proxyHost", host);
        addSystemProperty(args, "-Dhttp.proxyPort", String.valueOf(port));
        addSystemProperty(args, "-Dhttps.proxyHost", host);
        addSystemProperty(args, "-Dhttps.proxyPort", String.valueOf(port));
        String user = ConfigManager.getProxyUser();
        if (user != null && !user.isEmpty()) {
            String password = ConfigManager.getProxyPassword();
            addSystemProperty(args, "-Dhttp.proxyUser", user);
            addSystemProperty(args, "-Dhttp.proxyPassword", password);
            addSystemProperty(args, "-Dhttps.proxyUser", user);
            addSystemProperty(args, "-Dhttps.proxyPassword", password);
        }
    }

    private static void addSystemProperty(List<String> args, String key, String value) {
        if (value == null) value = "";
        String entry = key + "=" + value;
        if (!args.contains(entry)) {
            args.add(entry);
        }
    }

    private List<String> sanitizeJvmArgs(List<String> rawArgs, int javaVersion) {
        String gcToKeep = null;
        for (String arg : rawArgs) {
            if (isGcSelection(arg) && gcSupportedOn(arg, javaVersion)) {
                gcToKeep = arg;
            }
        }
        List<String> result = new ArrayList<>();
        for (String arg : rawArgs) {
            if (isGcSelection(arg)) {
                if (arg.equals(gcToKeep)) {
                    result.add(arg);
                } else {
                    NeoKitLogger.info("Removed conflicting GC flag: " + arg + " (kept: " + gcToKeep + ")");
                }
            } else {
                result.add(arg);
            }
        }
        return result;
    }

    private static boolean isGcSelection(String arg) {
        return arg.equals("-XX:+UseG1GC") || arg.equals("-XX:+UseZGC") || arg.equals("-XX:+UseParallelGC")
                || arg.equals("-XX:+UseSerialGC") || arg.equals("-XX:+UseConcMarkSweepGC")
                || arg.equals("-XX:+UseShenandoahGC") || arg.equals("-XX:+UseEpsilonGC");
    }

    private static boolean gcSupportedOn(String gc, int javaVersion) {
        return switch (gc) {
            case "-XX:+UseG1GC", "-XX:+UseParallelGC", "-XX:+UseSerialGC" -> true;
            case "-XX:+UseZGC", "-XX:+UseEpsilonGC" -> javaVersion >= 11;
            case "-XX:+UseShenandoahGC" -> javaVersion >= 12;
            case "-XX:+UseConcMarkSweepGC" -> javaVersion < 14;
            default -> true;
        };
    }

    private List<String> buildGameArgs(JsonObject versionJson, String versionId, String authMode, Path mcDir, Version version, boolean oneConfigTweak) {
        List<String> args = new ArrayList<>();

        String username = ConfigManager.getUsername().isEmpty() ? "Player" : ConfigManager.getUsername();
        String uuid = ConfigManager.getUUID().isEmpty() ? StringUtils.generateOfflineUUID(username) : ConfigManager.getUUID();
        String accessToken = ConfigManager.getAccessToken().isEmpty() ? "0" : ConfigManager.getAccessToken();
        String userType = "online".equals(authMode) ? "microsoft" : "legacy";
        String assetIndex = versionFileService.getAssetIndex(version, mcDir);

        if (versionJson != null && versionJson.has("arguments") && versionJson.getAsJsonObject("arguments").has("game")) {
            Map<String, String> vars = new HashMap<>();
            vars.put("auth_player_name", username);
            vars.put("version_name", versionId);
            vars.put("game_directory", mcDir.toAbsolutePath().toString());
            vars.put("assets_root", mcDir.resolve("assets").toAbsolutePath().toString());
            vars.put("assets_index_name", assetIndex);
            vars.put("auth_uuid", uuid);
            vars.put("auth_access_token", accessToken);
            vars.put("user_type", userType);
            vars.put("version_type", "release");
            vars.put("clientid", "");
            vars.put("auth_xuid", "");
            vars.put("user_properties", "{}");
            vars.put("quickPlayPath", mcDir.resolve("quickPlay").toAbsolutePath().toString());
            vars.put("quickPlaySingleplayer", "");
            vars.put("quickPlayMultiplayer", "");
            vars.put("quickPlayRealms", "");

            args.addAll(processArgumentsArray(versionJson.getAsJsonObject("arguments").getAsJsonArray("game"), vars));
        } else if (versionJson != null && versionJson.has("minecraftArguments")) {
            String mcArgs = versionJson.get("minecraftArguments").getAsString();
            Map<String, String> vars = new HashMap<>();
            vars.put("auth_player_name", username);
            vars.put("version_name", versionId);
            vars.put("game_directory", mcDir.toAbsolutePath().toString());
            vars.put("assets_root", mcDir.resolve("assets").toAbsolutePath().toString());
            vars.put("assets_index_name", assetIndex);
            vars.put("auth_uuid", uuid);
            vars.put("auth_access_token", accessToken);
            vars.put("user_type", userType);
            vars.put("user_properties", "{}");

            for (String part : mcArgs.split(" ")) {
                String replaced = part;
                for (Map.Entry<String, String> e : vars.entrySet()) {
                    replaced = replaced.replace("${" + e.getKey() + "}", e.getValue());
                }
                args.add(replaced);
            }
        } else {
            args.add("--username"); args.add(username);
            args.add("--uuid"); args.add(uuid);
            args.add("--accessToken"); args.add(accessToken);
            args.add("--version"); args.add(versionId);
            args.add("--assetsDir"); args.add(mcDir.resolve("assets").toAbsolutePath().toString());
            args.add("--assetIndex"); args.add(assetIndex);
            args.add("--userType"); args.add(userType);
            args.add("--versionType"); args.add("release");
            args.add("--gameDir"); args.add(mcDir.toAbsolutePath().toString());
        }

        if (oneConfigTweak) {
            args.add("--tweakClass");
            args.add(libraryResolver.getOneConfigTweakClass());
            NeoKitLogger.info("Registered OneConfig launchwrapper tweaker for launchwrapper-based version");
        }

        return args;
    }

    private List<String> processArgumentsArray(JsonArray entries, Map<String, String> vars) {
        List<String> result = new ArrayList<>();
        for (JsonElement entry : entries) {
            if (entry.isJsonPrimitive()) {
                String value = entry.getAsString();
                for (Map.Entry<String, String> e : vars.entrySet()) {
                    value = value.replace("${" + e.getKey() + "}", e.getValue());
                }
                result.add(value);
            } else if (entry.isJsonObject()) {
                JsonObject obj = entry.getAsJsonObject();
                if (obj.has("rules") && !libraryResolver.evaluateRules(obj.getAsJsonArray("rules"))) {
                    continue;
                }
                if (obj.has("value")) {
                    JsonElement val = obj.get("value");
                    if (val.isJsonArray()) {
                        for (JsonElement v : val.getAsJsonArray()) {
                            String s = v.getAsString();
                            for (Map.Entry<String, String> e : vars.entrySet()) {
                                s = s.replace("${" + e.getKey() + "}", e.getValue());
                            }
                            result.add(s);
                        }
                    } else {
                        String s = val.getAsString();
                        for (Map.Entry<String, String> e : vars.entrySet()) {
                            s = s.replace("${" + e.getKey() + "}", e.getValue());
                        }
                        result.add(s);
                    }
                }
            }
        }
        return result;
    }
}
