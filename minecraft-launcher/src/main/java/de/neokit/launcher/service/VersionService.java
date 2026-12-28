package de.neokit.launcher.service;

import de.neokit.launcher.version_manager.Version;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public interface VersionService {
    CompletableFuture<List<Version>> loadVersionsAsync();
    Optional<Version> findVersion(String id);
    List<Version> searchVersions(String query);
    void clearCache();
    boolean importCustomVersion(String name, String description, String jarPath, String jsonPath, String type);
    boolean importFromDirectory(String name, String description, String sourceDir, String type);
    boolean removeCustomVersion(String id);
    List<Version> getCustomVersions();
    boolean isCustomVersion(String id);
    void registerOptifineVersion(String optifineVersionId, String baseVersionId);
    int importLauncherProfiles(java.nio.file.Path filePath);
}
