package de.neokit.launcher.ui.auth;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import de.neokit.launcher.config.ConfigManager;
import de.neokit.launcher.utils.NeoKitLogger;
import de.neokit.launcher.utils.StringUtils;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Manages authentication for Minecraft launcher.
 * Supports offline, demo, and online (Microsoft account) authentication.
 */
public class AuthManager {
    
    // Authentication modes
    public static final String AUTH_OFFLINE = "offline";
    public static final String AUTH_DEMO = "demo";
    public static final String AUTH_ONLINE = "online";
    
    private static String username = "Player";
    private static String uuid = StringUtils.generateOfflineUUID("Player");
    private static String accessToken = "";
    private static String refreshToken = "";
    private static boolean authenticated = false;
    private static final Gson GSON = new GsonBuilder().create();
    
    /**
     * Initialize authentication from config
     */
    public static void init() {
        username = ConfigManager.getUsername();
        uuid = ConfigManager.getUUID();
        accessToken = ConfigManager.getAccessToken();
        refreshToken = ConfigManager.getRefreshToken();
        authenticated = !username.isEmpty() && !uuid.isEmpty() && !accessToken.isEmpty();
        
        if (username.isEmpty()) {
            username = "Player";
            ConfigManager.setUsername(username);
        }
        if (uuid.isEmpty() || !StringUtils.isValidUUID(uuid)) {
            uuid = StringUtils.generateOfflineUUID(username);
            ConfigManager.setUUID(uuid);
        }
    }
    
    /**
     * Check if user is authenticated
     */
    public static boolean isAuthenticated() {
        return authenticated;
    }
    
    /**
     * Get authentication mode
     */
    public static String getAuthMode() {
        return ConfigManager.getAuthMode();
    }
    
    /**
     * Set authentication mode
     */
    public static void setAuthMode(String mode) {
        ConfigManager.setAuthMode(mode);
        authenticated = AUTH_ONLINE.equals(mode) && !accessToken.isEmpty();
        NeoKitLogger.info("Auth mode set to: " + mode);
    }
    
    /**
     * Get username
     */
    public static String getUsername() {
        return username;
    }
    
    /**
     * Set username
     */
    public static void setUsername(String newUsername) {
        username = newUsername;
        ConfigManager.setUsername(newUsername);
        if (uuid.isEmpty() || !StringUtils.isValidUUID(uuid)) {
            uuid = StringUtils.generateOfflineUUID(newUsername);
            ConfigManager.setUUID(uuid);
        }
        NeoKitLogger.info("Username set to: " + newUsername);
    }
    
    /**
     * Get UUID
     */
    public static String getUUID() {
        return uuid;
    }
    
    /**
     * Set UUID
     */
    public static void setUUID(String newUUID) {
        uuid = newUUID;
        ConfigManager.setUUID(newUUID);
        NeoKitLogger.info("UUID set to: " + newUUID);
    }
    
    /**
     * Get access token
     */
    public static String getAccessToken() {
        return accessToken;
    }
    
    /**
     * Set access token
     */
    public static void setAccessToken(String token) {
        accessToken = token;
        ConfigManager.setAccessToken(token);
        authenticated = !token.isEmpty() && AUTH_ONLINE.equals(getAuthMode());
        NeoKitLogger.info("Access token " + (token.isEmpty() ? "cleared" : "set"));
    }
    
    /**
     * Get refresh token
     */
    public static String getRefreshToken() {
        return refreshToken;
    }
    
    /**
     * Set refresh token
     */
    public static void setRefreshToken(String token) {
        refreshToken = token;
        ConfigManager.setRefreshToken(token);
        NeoKitLogger.info("Refresh token " + (token.isEmpty() ? "cleared" : "set"));
    }
    
    /**
     * Login with offline credentials
     */
    public static void loginOffline(String username) {
        setAuthMode(AUTH_OFFLINE);
        setUsername(username);
        setAccessToken("");
        setRefreshToken("");
        setUUID(StringUtils.generateOfflineUUID(username));
        authenticated = true;
        NeoKitLogger.info("Logged in offline as: " + username);
    }
    
    /**
     * Login with demo mode
     */
    public static void loginDemo() {
        setAuthMode(AUTH_DEMO);
        setUsername("DemoPlayer");
        setAccessToken("");
        setRefreshToken("");
        setUUID("00000000-0000-0000-0000-000000000000");
        authenticated = false; // Demo mode doesn't count as authenticated
        NeoKitLogger.info("Logged in demo mode");
    }
    
    /**
     * Login with Microsoft account (Device Code flow)
     */
    public static CompletableFuture<MicrosoftAuthProvider.AuthResult> loginMicrosoft(MicrosoftAuthProvider.Callback callback) {
        return MicrosoftAuthProvider.startDeviceCodeFlow(callback);
    }
    
    /**
     * Refresh Microsoft session using stored refresh token
     */
    public static CompletableFuture<MicrosoftAuthProvider.AuthResult> refreshMicrosoftSession() {
        return MicrosoftAuthProvider.refreshSession();
    }
    
    /**
     * Logout
     */
    public static void logout() {
        authenticated = false;
        setAccessToken("");
        setRefreshToken("");
        NeoKitLogger.info("Logged out");
    }
    
    /**
     * Get launch arguments for current auth mode
     */
    public static String[] getLaunchArguments() {
        String mode = getAuthMode();
        
        switch (mode) {
            case AUTH_DEMO:
                return new String[]{"--demo"};
            case AUTH_ONLINE:
                return new String[]{
                    "--username", username,
                    "--uuid", uuid,
                    "--accessToken", accessToken,
                    "--userType", "mojang",
                    "--versionType", "release"
                };
            case AUTH_OFFLINE:
            default:
                return new String[]{
                    "--username", username,
                    "--uuid", uuid,
                    "--accessToken", "0",
                    "--userType", "legacy",
                    "--versionType", "release"
                };
        }
    }
    
    /**
     * Generate offline UUID from username using SHA-1 (Minecraft compatible)
     */
    public static String generateOfflineUUID(String username) {
        return StringUtils.generateOfflineUUID(username);
    }
    
    /**
     * Generate a random UUID
     */
    public static String generateRandomUUID() {
        return UUID.randomUUID().toString();
    }
    
    /**
     * Clear all credentials
     */
    public static void clearCredentials() {
        username = "Player";
        uuid = "";
        accessToken = "";
        refreshToken = "";
        authenticated = false;
        ConfigManager.setUsername(username);
        ConfigManager.setUUID(uuid);
        ConfigManager.setAccessToken(accessToken);
        ConfigManager.setRefreshToken(refreshToken);
        ConfigManager.setAuthMode(AUTH_OFFLINE);
        NeoKitLogger.info("All credentials cleared");
    }
    
    /**
     * Get session info for display
     */
    public static String getSessionInfo() {
        if (!authenticated) {
            if (getAuthMode().equals(AUTH_DEMO)) {
                return "Demo Mode";
            }
            return "Not Authenticated (Offline)";
        }
        return "Logged in as: " + username + " (" + getAuthMode() + ")";
    }
}
