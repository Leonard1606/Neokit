package de.neokit.launcher.service;

import de.neokit.launcher.config.ConfigManager;
import de.neokit.launcher.config.ConfigManager.LaunchProfile;
import de.neokit.launcher.framework.ServiceRegistry;

import java.util.List;

public class ConfigServiceImpl implements ConfigService {

    public ConfigServiceImpl() {
        ServiceRegistry.getInstance().register(ConfigService.class, this);
    }

    @Override public String getJavaPath() { return ConfigManager.getJavaPath(); }
    @Override public void setJavaPath(String path) { ConfigManager.setJavaPath(path); }
    @Override public String getTheme() { return ConfigManager.getTheme(); }
    @Override public void setTheme(String theme) { ConfigManager.setTheme(theme); }
    @Override public String getLastVersion() { return ConfigManager.getLastVersion(); }
    @Override public void setLastVersion(String version) { ConfigManager.setLastVersion(version); }
    @Override public String getMinecraftDirectory() { return ConfigManager.getMinecraftDirectory(); }
    @Override public void setMinecraftDirectory(String dir) { ConfigManager.setMinecraftDirectory(dir); }
    @Override public String getAuthMode() { return ConfigManager.getAuthMode(); }
    @Override public void setAuthMode(String mode) { ConfigManager.setAuthMode(mode); }
    @Override public boolean isRememberMe() { return ConfigManager.isRememberMe(); }
    @Override public void setRememberMe(boolean remember) { ConfigManager.setRememberMe(remember); }
    @Override public String getAccessToken() { return ConfigManager.getAccessToken(); }
    @Override public void setAccessToken(String token) { ConfigManager.setAccessToken(token); }
    @Override public String getRefreshToken() { return ConfigManager.getRefreshToken(); }
    @Override public void setRefreshToken(String token) { ConfigManager.setRefreshToken(token); }
    @Override public String getUUID() { return ConfigManager.getUUID(); }
    @Override public void setUUID(String uuid) { ConfigManager.setUUID(uuid); }
    @Override public String getUsername() { return ConfigManager.getUsername(); }
    @Override public void setUsername(String username) { ConfigManager.setUsername(username); }
    @Override public int getMaxRam() { return ConfigManager.getMaxRam(); }
    @Override public void setMaxRam(int ram) { ConfigManager.setMaxRam(ram); }
    @Override public int getMinRam() { return ConfigManager.getMinRam(); }
    @Override public void setMinRam(int ram) { ConfigManager.setMinRam(ram); }
    @Override public String getCurrentSkinId() { return ConfigManager.getCurrentSkinId(); }
    @Override public void setCurrentSkinId(String id) { ConfigManager.setCurrentSkinId(id); }
    @Override public String getJVMArgs() { return ConfigManager.getJVMArgs(); }
    @Override public void setJVMArgs(String args) { ConfigManager.setJVMArgs(args); }
    @Override public String getSkinUrl() { return ConfigManager.getSkinUrl(); }
    @Override public void setSkinUrl(String url) { ConfigManager.setSkinUrl(url); }
    @Override public boolean isOptifineEnabled() { return ConfigManager.isOptifineEnabled(); }
    @Override public void setOptifineEnabled(boolean enabled) { ConfigManager.setOptifineEnabled(enabled); }
    @Override public boolean isAuthenticated() { return ConfigManager.isAuthenticated(); }
    @Override public List<LaunchProfile> getProfiles() { return ConfigManager.getProfiles(); }
    @Override public void setProfiles(List<LaunchProfile> profiles) { ConfigManager.setProfiles(profiles); }
    @Override public LaunchProfile getActiveProfile() { return ConfigManager.getActiveProfile(); }
    @Override public void setActiveProfile(String profileId) { ConfigManager.setActiveProfile(profileId); }
    @Override public void applyProfile(LaunchProfile profile) { ConfigManager.applyProfile(profile); }
    @Override public void syncLauncherProfiles() { ConfigManager.syncLauncherProfiles(); }
}
