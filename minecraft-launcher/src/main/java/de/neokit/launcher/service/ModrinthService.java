package de.neokit.launcher.service;

import de.neokit.launcher.modrinth.ModrinthProject;
import de.neokit.launcher.modrinth.ModrinthSearchResult;
import de.neokit.launcher.modrinth.ModrinthVersion;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface ModrinthService {
    CompletableFuture<ModrinthSearchResult> searchMods(String query, String loader, String gameVersion, String category, String sort, int limit, int offset);
    CompletableFuture<ModrinthProject> getProject(String slugOrId);
    CompletableFuture<List<ModrinthVersion>> getProjectVersions(String slugOrId, String loader, String gameVersion);
    CompletableFuture<List<String>> getCategories();
    CompletableFuture<List<String>> getLoaders();
    CompletableFuture<List<String>> getGameVersions();
    CompletableFuture<Boolean> downloadFile(String url, Path targetPath);
}
