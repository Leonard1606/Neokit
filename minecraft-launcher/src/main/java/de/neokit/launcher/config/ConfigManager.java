package de.neokit.launcher.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import de.neokit.launcher.framework.ServiceRegistry;
import de.neokit.launcher.service.EncryptionService;
import de.neokit.launcher.utils.NeoKitLogger;
import de.neokit.launcher.utils.PlatformPaths;
import de.neokit.launcher.utils.ShutdownManager;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.UUID;

public class ConfigManager {

    private static final Path CONFIG_PATH = PlatformPaths.getConfigFile();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static EncryptionService encryption;
    private static AppConfig config;

    private static EncryptionService encryption() {
        if (encryption == null) {
            encryption = ServiceRegistry.getInstance().get(EncryptionService.class);
        }
        return encryption;
    }

    public static void loadConfig() {
        try {
            Path source = CONFIG_PATH;
            if (!Files.exists(source) && PlatformPaths.isLinux() && Files.exists(Paths.get("config.json"))) {
                source = Paths.get("config.json");
                NeoKitLogger.info("Importing legacy config from " + source.toAbsolutePath());
            }
            if (Files.exists(source)) {
                String json = Files.readString(source, StandardCharsets.UTF_8);
                config = GSON.fromJson(json, AppConfig.class);
                if (config == null) config = new AppConfig();
                NeoKitLogger.info("Config loaded from " + source.toAbsolutePath());
                if (!source.equals(CONFIG_PATH)) saveConfig();
            } else {
                config = new AppConfig();
                NeoKitLogger.info("No config found, using defaults");
                saveConfig();
            }
            if (isProxyEnabled()) {
                applyProxySystemProperties();
            }
        } catch (Exception e) {
            NeoKitLogger.error("Failed to load config", e);
            config = new AppConfig();
        }
    }

    public static boolean isProxyEnabled() { return config.proxyEnabled; }
    public static String getProxyHost() { return config.proxyHost; }
    public static int getProxyPort() { return config.proxyPort > 0 ? config.proxyPort : 8080; }
    public static String getProxyUser() { return config.proxyUser; }
    public static String getProxyPassword() {
        return decryptOrClear(config.proxyPassword, () -> { config.proxyPassword = ""; saveConfig(); });
    }

    public static void setProxy(boolean enabled, String host, int port, String user, String password) {
        config.proxyEnabled = enabled;
        config.proxyHost = host;
        config.proxyPort = port;
        config.proxyUser = user;
        config.proxyPassword = (password == null || password.isEmpty()) ? "" : encryption().encrypt(password);
        saveConfig();
        if (enabled) {
            applyProxySystemProperties();
        } else {
            clearProxySystemProperties();
        }
        ShutdownManager.getInstance().reconfigureProxy();
    }

    private static void applyProxySystemProperties() {
        if (config.proxyHost == null || config.proxyHost.isEmpty()) return;
        int port = getProxyPort();
        System.setProperty("http.proxyHost", config.proxyHost);
        System.setProperty("http.proxyPort", String.valueOf(port));
        System.setProperty("https.proxyHost", config.proxyHost);
        System.setProperty("https.proxyPort", String.valueOf(port));
        if (config.proxyUser != null && !config.proxyUser.isEmpty()) {
            System.setProperty("http.proxyUser", config.proxyUser);
            System.setProperty("http.proxyPassword", getProxyPassword());
            System.setProperty("https.proxyUser", config.proxyUser);
            System.setProperty("https.proxyPassword", getProxyPassword());
        }
        NeoKitLogger.info("Applied proxy configuration: " + config.proxyHost + ":" + port);
    }

    private static void clearProxySystemProperties() {
        for (String key : new String[]{"http.proxyHost", "http.proxyPort", "https.proxyHost", "https.proxyPort",
                "http.proxyUser", "http.proxyPassword", "https.proxyUser", "https.proxyPassword"}) {
            System.clearProperty(key);
        }
        NeoKitLogger.info("Cleared proxy configuration");
    }

    public static void saveConfig() {
        try {
            String json = GSON.toJson(config);
            if (CONFIG_PATH.getParent() != null) {
                Files.createDirectories(CONFIG_PATH.getParent());
            }
            Files.writeString(CONFIG_PATH, json, StandardCharsets.UTF_8);
        } catch (IOException e) {
            NeoKitLogger.error("Failed to save config", e);
        }
    }

    public static String getJavaPath() { return config.javaPath; }
    public static void setJavaPath(String v) { config.javaPath = v; saveConfig(); }

    public static String getTheme() { return config.theme; }
    public static void setTheme(String v) { config.theme = v; saveConfig(); }

    public static String getLastVersion() { return config.lastVersion; }
    public static void setLastVersion(String v) { config.lastVersion = v; saveConfig(); }

    public static String getMinecraftDirectory() { return config.minecraftDirectory; }
    public static void setMinecraftDirectory(String v) { config.minecraftDirectory = v; saveConfig(); }

    public static String getAuthMode() { return config.authMode; }
    public static void setAuthMode(String v) { config.authMode = v; saveConfig(); }

    public static boolean isRememberMe() { return config.rememberMe; }
    public static void setRememberMe(boolean v) { config.rememberMe = v; saveConfig(); }

    public static String getAccessToken() {
        return decryptOrClear(config.accessToken, () -> { config.accessToken = ""; saveConfig(); });
    }
    public static void setAccessToken(String v) {
        config.accessToken = v == null || v.isEmpty() ? "" : encryption().encrypt(v);
        saveConfig();
    }

    public static String getRefreshToken() {
        return decryptOrClear(config.refreshToken, () -> { config.refreshToken = ""; saveConfig(); });
    }
    public static void setRefreshToken(String v) {
        config.refreshToken = v == null || v.isEmpty() ? "" : encryption().encrypt(v);
        saveConfig();
    }

    /**
     * Entschlüsselt ein gespeichertes Geheimnis. Schlägt die Entschlüsselung fehl
     * (z. B. weil der Master-Key verloren oder geändert wurde), wird der defekte Wert
     * einmalig gelöscht, damit nicht bei jedem Start ein Fehler auftritt.
     */
    private static String decryptOrClear(String encrypted, Runnable clearField) {
        if (encrypted == null || encrypted.isEmpty()) return "";
        String decrypted = encryption().decrypt(encrypted);
        if (decrypted.isEmpty()) {
            NeoKitLogger.warning("Gespeichertes Geheimnis ist nicht mehr entschlüsselbar "
                    + "(Master-Key wurde geändert oder ist verloren). Der Wert wird gelöscht – bitte neu anmelden.");
            clearField.run();
        }
        return decrypted;
    }

    public static String getUUID() { return config.uuid; }
    public static void setUUID(String v) { config.uuid = v; saveConfig(); }

    public static String getUsername() { return config.username; }
    public static void setUsername(String v) { config.username = v; saveConfig(); }

    public static int getMaxRam() { return config.maxRam > 0 ? config.maxRam : 2; }
    public static void setMaxRam(int v) { config.maxRam = v; saveConfig(); }

    public static int getMinRam() { return config.minRam > 0 ? config.minRam : 1; }
    public static void setMinRam(int v) { config.minRam = v; saveConfig(); }

    public static String getCurrentSkinId() { return config.currentSkinId; }
    public static void setCurrentSkinId(String v) { config.currentSkinId = v; saveConfig(); }

    public static String getJVMArgs() { return config.jvmArgs; }
    public static void setJVMArgs(String v) { config.jvmArgs = v; saveConfig(); }

    public static String getSkinUrl() { return config.skinUrl; }
    public static void setSkinUrl(String v) { config.skinUrl = v; saveConfig(); }

    public static boolean isOfflineSkinEnabled() { return config.offlineSkinEnabled; }
    public static void setOfflineSkinEnabled(boolean v) { config.offlineSkinEnabled = v; saveConfig(); }

    public static boolean isOptifineEnabled() { return config.optifineEnabled; }
    public static void setOptifineEnabled(boolean v) { config.optifineEnabled = v; saveConfig(); }

    public static int getFpsLimit() { return config.fpsLimit; }
    public static void setFpsLimit(int v) { config.fpsLimit = v; saveConfig(); }

    public static String getGraphicsQuality() { return config.graphicsQuality; }
    public static void setGraphicsQuality(String v) { config.graphicsQuality = v; saveConfig(); }

    public static java.util.List<LaunchProfile> getProfiles() {
        if (config.profiles == null) config.profiles = new java.util.ArrayList<>();
        return config.profiles;
    }

    public static void setProfiles(java.util.List<LaunchProfile> profiles) {
        config.profiles = profiles;
        saveConfig();
    }

    public static LaunchProfile getActiveProfile() {
        String id = config.activeProfile;
        if (id == null || id.isEmpty()) return null;
        for (LaunchProfile p : getProfiles()) {
            if (p.id.equals(id)) return p;
        }
        return null;
    }

    public static void setActiveProfile(String profileId) {
        config.activeProfile = profileId;
        saveConfig();
    }

    public static String getPreferredBrowser() { return config.preferredBrowser; }
    public static void setPreferredBrowser(String v) { config.preferredBrowser = v; saveConfig(); }

    public static String getSelectedLoader() { return config.selectedLoader; }
    public static void setSelectedLoader(String v) { config.selectedLoader = v; saveConfig(); }

    public static void applyProfile(LaunchProfile profile) {
        if (profile == null) return;
        if (profile.lastVersion != null && !profile.lastVersion.isEmpty())
            setLastVersion(profile.lastVersion);
        if (profile.jvmArgs != null)
            setJVMArgs(profile.jvmArgs);
        if (profile.maxRam > 0)
            setMaxRam(profile.maxRam);
        if (profile.minRam > 0)
            setMinRam(profile.minRam);
        setOptifineEnabled(profile.optifineEnabled);
        if (profile.javaPath != null && !profile.javaPath.isEmpty())
            setJavaPath(profile.javaPath);
        setActiveProfile(profile.id);
    }

    public static class LaunchProfile {
        public String id;
        public String name;
        public String lastVersion;
        public String jvmArgs;
        public int maxRam;
        public int minRam;
        public boolean optifineEnabled;
        public String javaPath;

        public LaunchProfile() {
            this.id = UUID.randomUUID().toString();
            this.name = "New Profile";
            this.jvmArgs = "";
            this.maxRam = 2;
            this.minRam = 1;
            this.optifineEnabled = false;
            this.javaPath = "auto";
        }
    }

    public static boolean isAuthenticated() {
        return !getUsername().isEmpty() && !getUUID().isEmpty();
    }

    public static void syncLauncherProfiles() {
        try {
            Path mcDir = Paths.get(getMinecraftDirectory()).toAbsolutePath().normalize();
            Path profilesFile = mcDir.resolve("launcher_profiles.json");

            UUID profileUuid = UUID.nameUUIDFromBytes("neokit".getBytes(StandardCharsets.UTF_8));

            JsonObject profile = new JsonObject();
            profile.addProperty("name", "NeoKit");
            profile.addProperty("type", "custom");
            profile.addProperty("icon", "Grass");
            profile.addProperty("lastVersionId", getLastVersion());
            profile.addProperty("gameDir", mcDir.toAbsolutePath().toString());
            profile.addProperty("javaDir", getJavaPath());
            profile.addProperty("javaArgs", config.jvmArgs);
            profile.addProperty("created", Instant.now().toString());
            profile.addProperty("lastUsed", Instant.now().toString());

            JsonObject profiles = new JsonObject();
            profiles.add(profileUuid.toString(), profile);

            JsonObject root = new JsonObject();
            root.add("profiles", profiles);
            root.addProperty("selectedProfile", profileUuid.toString());
            root.addProperty("clientToken", UUID.nameUUIDFromBytes("neokit-client".getBytes(StandardCharsets.UTF_8)).toString());
            root.addProperty("profilesVersion", 2);

            Files.createDirectories(profilesFile.getParent());
            Files.writeString(profilesFile, GSON.toJson(root));
        } catch (Exception e) {
            NeoKitLogger.warning("Failed to sync launcher_profiles.json: " + e.getMessage());
        }
    }

    public static class AppConfig {
        public String javaPath = "auto";
        public String theme = "norisk-dark";
        public String lastVersion = "";
        public String minecraftDirectory = PlatformPaths.getMinecraftDirectory().toString();
        public String authMode = "offline";
        public boolean rememberMe = false;
        public String accessToken = "";
        public String refreshToken = "";
        public String uuid = "";
        public String username = "";
        public int maxRam = 2;
        public int minRam = 1;
        public String currentSkinId = "steve";
        public String jvmArgs = "";
        public String skinUrl = "";
        public boolean offlineSkinEnabled = true;
        public boolean optifineEnabled = false;
        public int fpsLimit = 0;
        public String graphicsQuality = "fast";
        public String preferredBrowser = "";
        public String selectedLoader = "none";
        public boolean proxyEnabled = false;
        public String proxyHost = "";
        public int proxyPort = 8080;
        public String proxyUser = "";
        public String proxyPassword = "";
        public java.util.List<LaunchProfile> profiles = new java.util.ArrayList<>();
        public String activeProfile = "";
    }

}
