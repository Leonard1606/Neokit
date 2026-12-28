package de.neokit.launcher.service;

import de.neokit.launcher.config.ConfigManager.LaunchProfile;

public interface ConfigService {
    String getJavaPath();
    void setJavaPath(String path);
    String getTheme();
    void setTheme(String theme);
    String getLastVersion();
    void setLastVersion(String version);
    String getMinecraftDirectory();
    void setMinecraftDirectory(String dir);
    String getAuthMode();
    void setAuthMode(String mode);
    boolean isRememberMe();
    void setRememberMe(boolean remember);
    String getAccessToken();
    void setAccessToken(String token);
    String getRefreshToken();
    void setRefreshToken(String token);
    String getUUID();
    void setUUID(String uuid);
    String getUsername();
    void setUsername(String username);
    int getMaxRam();
    void setMaxRam(int ram);
    int getMinRam();
    void setMinRam(int ram);
    String getCurrentSkinId();
    void setCurrentSkinId(String id);
    String getJVMArgs();
    void setJVMArgs(String args);
    String getSkinUrl();
    void setSkinUrl(String url);
    boolean isOptifineEnabled();
    void setOptifineEnabled(boolean enabled);
    boolean isAuthenticated();

    java.util.List<LaunchProfile> getProfiles();
    void setProfiles(java.util.List<LaunchProfile> profiles);
    LaunchProfile getActiveProfile();
    void setActiveProfile(String profileId);
    void applyProfile(LaunchProfile profile);
    void syncLauncherProfiles();
}
