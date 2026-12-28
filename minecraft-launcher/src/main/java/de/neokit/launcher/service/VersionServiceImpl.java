package de.neokit.launcher.service;

import de.neokit.launcher.framework.ServiceRegistry;
import de.neokit.launcher.version_manager.Version;
import de.neokit.launcher.version_manager.VersionManager;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class VersionServiceImpl implements VersionService {

    public VersionServiceImpl() {
        ServiceRegistry.getInstance().register(VersionService.class, this);
    }

    @Override public CompletableFuture<List<Version>> loadVersionsAsync() { return VersionManager.loadVersionsAsync(); }
    @Override public Optional<Version> findVersion(String id) { return VersionManager.findVersion(id); }
    @Override public List<Version> searchVersions(String query) { return VersionManager.searchVersions(query); }
    @Override public void clearCache() { VersionManager.clearCache(); }
    @Override public boolean importCustomVersion(String name, String description, String jarPath, String jsonPath, String type) {
        return VersionManager.importCustomVersion(name, description, jarPath, jsonPath, type);
    }
    @Override public boolean importFromDirectory(String name, String description, String sourceDir, String type) {
        return VersionManager.importFromDirectory(name, description, sourceDir, type);
    }
    @Override public boolean removeCustomVersion(String id) { return VersionManager.removeCustomVersion(id); }
    @Override public List<Version> getCustomVersions() { return VersionManager.getCustomVersions(); }
    @Override public boolean isCustomVersion(String id) { return VersionManager.isCustomVersion(id); }
    @Override public void registerOptifineVersion(String optifineVersionId, String baseVersionId) {
        VersionManager.registerOptifineVersion(optifineVersionId, baseVersionId);
    }
    @Override public int importLauncherProfiles(Path filePath) { return VersionManager.importLauncherProfiles(filePath); }
}
