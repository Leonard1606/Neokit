package de.neokit.launcher.modrinth;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.neokit.launcher.utils.NeoKitLogger;
import de.neokit.launcher.utils.ShutdownManager;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class ModrinthApi {

    private static final String BASE_URL = "https://api.modrinth.com/v2";
    private static final String USER_AGENT = "NeoKitLauncher/1.0.0";
    private static final HttpClient HTTP = ShutdownManager.getInstance().getHttpClient();
    private static final Gson GSON = new Gson();

    public static HttpClient getHttpClient() {
        return HTTP;
    }

    public static CompletableFuture<ModrinthSearchResult> searchMods(String query, String loader, String gameVersion, String category, String sort, int limit, int offset) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                List<String> queryParams = new ArrayList<>();
                queryParams.add("limit=" + limit);
                queryParams.add("offset=" + offset);

                String sortIndex = switch (sort != null ? sort : "relevance") {
                    case "downloads" -> "downloads";
                    case "newest" -> "newest";
                    case "updated" -> "updated";
                    default -> "relevance";
                };
                queryParams.add("index=" + sortIndex);

                List<String> facetParts = new ArrayList<>();
                facetParts.add("project_type:mod");

                if (loader != null && !loader.isEmpty()) {
                    facetParts.add("categories:" + loader);
                }
                if (gameVersion != null && !gameVersion.isEmpty()) {
                    facetParts.add("versions:" + gameVersion);
                }
                if (category != null && !category.isEmpty()) {
                    facetParts.add("categories:" + category);
                }

                String facetsJson = facetParts.stream()
                        .map(s -> "[\"" + s + "\"]")
                        .collect(java.util.stream.Collectors.joining(",", "[", "]"));
                String encodedFacets = java.net.URLEncoder.encode(facetsJson, java.nio.charset.StandardCharsets.UTF_8)
                        .replace("+", "%20");
                queryParams.add("facets=" + encodedFacets);

                if (query != null && !query.trim().isEmpty()) {
                    queryParams.add("query=" + java.net.URLEncoder.encode(query.trim(), java.nio.charset.StandardCharsets.UTF_8)
                            .replace("+", "%20"));
                }

                String fullUrl = BASE_URL + "/search?" + String.join("&", queryParams);

                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(fullUrl))
                        .header("User-Agent", USER_AGENT)
                        .header("Accept", "application/json")
                        .timeout(Duration.ofSeconds(15))
                        .GET()
                        .build();

                HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
                if (res.statusCode() == 200) {
                    ModrinthSearchResult result = GSON.fromJson(res.body(), ModrinthSearchResult.class);
                    if (result == null) {
                        result = new ModrinthSearchResult();
                    }
                    return result;
                } else {
                    String detail = res.body().substring(0, Math.min(200, res.body().length()));
                    NeoKitLogger.warning("Modrinth search failed: HTTP " + res.statusCode() + " body=" + detail);
                    ModrinthSearchResult result = new ModrinthSearchResult();
                    result.setStatusCode(res.statusCode());
                    result.setErrorMessage("Modrinth returned HTTP " + res.statusCode());
                    return result;
                }
            } catch (Exception e) {
                NeoKitLogger.error("Modrinth search error", e);
                ModrinthSearchResult result = new ModrinthSearchResult();
                result.setErrorMessage("Network request failed: " + e.getMessage());
                return result;
            }
        });
    }

    public static CompletableFuture<ModrinthProject> getProject(String slugOrId) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(BASE_URL + "/project/" + slugOrId))
                        .header("User-Agent", USER_AGENT)
                        .header("Accept", "application/json")
                        .timeout(Duration.ofSeconds(15))
                        .GET()
                        .build();

                HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
                if (res.statusCode() == 200) {
                    return GSON.fromJson(res.body(), ModrinthProject.class);
                } else {
                    NeoKitLogger.warning("Modrinth project fetch failed: HTTP " + res.statusCode());
                    return null;
                }
            } catch (Exception e) {
                NeoKitLogger.error("Modrinth project fetch error", e);
                return null;
            }
        });
    }

    public static CompletableFuture<List<ModrinthVersion>> getProjectVersions(String slugOrId, String loader, String gameVersion) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                StringBuilder url = new StringBuilder(BASE_URL + "/project/" + slugOrId + "/version?");
                List<String> params = new ArrayList<>();
                if (loader != null && !loader.isEmpty()) {
                    params.add("loaders=" + java.net.URLEncoder.encode("[\"" + loader + "\"]", java.nio.charset.StandardCharsets.UTF_8)
                            .replace("+", "%20"));
                }
                if (gameVersion != null && !gameVersion.isEmpty()) {
                    params.add("game_versions=" + java.net.URLEncoder.encode("[\"" + gameVersion + "\"]", java.nio.charset.StandardCharsets.UTF_8)
                            .replace("+", "%20"));
                }
                if (!params.isEmpty()) {
                    url.append(String.join("&", params));
                }

                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(url.toString()))
                        .header("User-Agent", USER_AGENT)
                        .header("Accept", "application/json")
                        .timeout(Duration.ofSeconds(15))
                        .GET()
                        .build();

                HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
                if (res.statusCode() == 200) {
                    JsonArray arr = GSON.fromJson(res.body(), JsonArray.class);
                    List<ModrinthVersion> versions = new ArrayList<>();
                    for (JsonElement el : arr) {
                        versions.add(GSON.fromJson(el, ModrinthVersion.class));
                    }
                    return versions;
                } else {
                    throw new IOException("Modrinth versions request failed with HTTP " + res.statusCode());
                }
            } catch (Exception e) {
                NeoKitLogger.error("Modrinth versions fetch error", e);
                throw new java.util.concurrent.CompletionException(
                        "Could not load versions from Modrinth", e);
            }
        });
    }

    public static CompletableFuture<List<String>> getCategories() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(BASE_URL + "/tag/category"))
                        .header("User-Agent", USER_AGENT)
                        .header("Accept", "application/json")
                        .timeout(Duration.ofSeconds(15))
                        .GET()
                        .build();

                HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
                if (res.statusCode() == 200) {
                    JsonArray arr = GSON.fromJson(res.body(), JsonArray.class);
                    List<String> categories = new ArrayList<>();
                    for (JsonElement el : arr) {
                        JsonObject obj = el.getAsJsonObject();
                        String header = obj.has("header") ? obj.get("header").getAsString() : null;
                        String name = obj.has("name") ? obj.get("name").getAsString() : null;
                        if (name != null && header != null && !header.equals("resolvable")) {
                            categories.add(name);
                        }
                    }
                    return categories;
                }
                return List.of();
            } catch (Exception e) {
                NeoKitLogger.error("Modrinth categories fetch error", e);
                return List.of();
            }
        });
    }

    public static CompletableFuture<List<String>> getLoaders() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(BASE_URL + "/tag/loader"))
                        .header("User-Agent", USER_AGENT)
                        .header("Accept", "application/json")
                        .timeout(Duration.ofSeconds(15))
                        .GET()
                        .build();

                HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
                if (res.statusCode() == 200) {
                    JsonArray arr = GSON.fromJson(res.body(), JsonArray.class);
                    List<String> loaders = new ArrayList<>();
                    for (JsonElement el : arr) {
                        JsonObject obj = el.getAsJsonObject();
                        loaders.add(obj.get("name").getAsString());
                    }
                    return loaders;
                }
                return List.of();
            } catch (Exception e) {
                NeoKitLogger.error("Modrinth loaders fetch error", e);
                return List.of();
            }
        });
    }

    private static volatile List<String> cachedGameVersions;
    private static volatile long gameVersionsFetchedAt = 0;
    private static final long GAME_VERSIONS_TTL_MS = 60 * 60 * 1000;

    public static CompletableFuture<List<String>> getGameVersions() {
        return CompletableFuture.supplyAsync(() -> {
            List<String> cached = cachedGameVersions;
            if (cached != null && System.currentTimeMillis() - gameVersionsFetchedAt < GAME_VERSIONS_TTL_MS) {
                return cached;
            }
            try {
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(BASE_URL + "/tag/game_version"))
                        .header("User-Agent", USER_AGENT)
                        .header("Accept", "application/json")
                        .timeout(Duration.ofSeconds(15))
                        .GET()
                        .build();

                HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
                if (res.statusCode() == 200) {
                    JsonArray arr = GSON.fromJson(res.body(), JsonArray.class);
                    List<String> versions = new ArrayList<>();
                    for (JsonElement el : arr) {
                        if (el.isJsonObject()) {
                            JsonObject obj = el.getAsJsonObject();
                            if (obj.has("version_string")) {
                                versions.add(obj.get("version_string").getAsString());
                            } else if (obj.has("version")) {
                                versions.add(obj.get("version").getAsString());
                            }
                        } else if (el.isJsonPrimitive()) {
                            versions.add(el.getAsString());
                        }
                    }
                    cachedGameVersions = versions;
                    gameVersionsFetchedAt = System.currentTimeMillis();
                    return versions;
                }
                return List.of();
            } catch (Exception e) {
                NeoKitLogger.error("Modrinth game versions fetch error", e);
                return List.of();
            }
        });
    }

    public static CompletableFuture<Boolean> downloadFile(String url, java.nio.file.Path targetPath) {
        return downloadFile(url, targetPath, null, null);
    }

    public static CompletableFuture<Boolean> downloadFile(String url, java.nio.file.Path targetPath, DownloadProgress progress) {
        return downloadFile(url, targetPath, progress, null);
    }

    @FunctionalInterface
    public interface DownloadProgress {
        boolean onProgress(long downloaded, long total);
    }

    public static CompletableFuture<Boolean> downloadFile(String url, java.nio.file.Path targetPath, DownloadProgress progress, String expectedSha1) {
        return de.neokit.launcher.utils.DownloadUtils.downloadFile(url, targetPath,
                        progress != null ? progress::onProgress : null, expectedSha1)
                .handle((path, ex) -> {
                    if (path != null) {
                        return true;
                    }
                    if (ex != null) {
                        Throwable cause = ex instanceof java.util.concurrent.CompletionException && ex.getCause() != null
                                ? ex.getCause() : ex;
                        if (cause instanceof java.io.FileNotFoundException) {
                            NeoKitLogger.warning("Modrinth download not found: " + targetPath.getFileName());
                        } else {
                            NeoKitLogger.warning("Modrinth download failed: " + targetPath.getFileName() + " - "
                                    + cause.getMessage());
                        }
                        return false;
                    }
                    return false;
                });
    }

    public static CompletableFuture<java.nio.file.Path> downloadFileOrThrow(
            String url, java.nio.file.Path targetPath, DownloadProgress progress, String expectedSha1) {
        return de.neokit.launcher.utils.DownloadUtils.downloadFile(url, targetPath,
                progress != null ? progress::onProgress : null, expectedSha1);
    }
}
