package de.neokit.launcher.service;

import de.neokit.launcher.framework.ServiceRegistry;
import de.neokit.launcher.modrinth.ModrinthApi;
import de.neokit.launcher.modrinth.ModrinthProject;
import de.neokit.launcher.modrinth.ModrinthSearchResult;
import de.neokit.launcher.modrinth.ModrinthVersion;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class ModrinthServiceImpl implements ModrinthService {

    public ModrinthServiceImpl() {
        ServiceRegistry.getInstance().register(ModrinthService.class, this);
    }

    @Override public CompletableFuture<ModrinthSearchResult> searchMods(String query, String loader, String gameVersion, String category, String sort, int limit, int offset) {
        return ModrinthApi.searchMods(query, loader, gameVersion, category, sort, limit, offset);
    }
    @Override public CompletableFuture<ModrinthProject> getProject(String slugOrId) { return ModrinthApi.getProject(slugOrId); }
    @Override public CompletableFuture<List<ModrinthVersion>> getProjectVersions(String slugOrId, String loader, String gameVersion) {
        return ModrinthApi.getProjectVersions(slugOrId, loader, gameVersion);
    }
    @Override public CompletableFuture<List<String>> getCategories() { return ModrinthApi.getCategories(); }
    @Override public CompletableFuture<List<String>> getLoaders() { return ModrinthApi.getLoaders(); }
    @Override public CompletableFuture<List<String>> getGameVersions() { return ModrinthApi.getGameVersions(); }
    @Override public CompletableFuture<Boolean> downloadFile(String url, Path targetPath) { return ModrinthApi.downloadFile(url, targetPath); }
}
