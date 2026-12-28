package de.neokit.launcher.loader;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import de.neokit.launcher.utils.NeoKitLogger;
import de.neokit.launcher.utils.PlatformPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class LoaderRegistry {

    private static final Path LOADERS_DIR = PlatformPaths.getDataDirectory("loaders");
    private static final Path REGISTRY_FILE = LOADERS_DIR.resolve("registry.json");
    private static final Path CACHE_DIR = PlatformPaths.getCacheDirectory("loaders/cache");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static final List<InstalledLoader> installed = new ArrayList<>();

    static {
        load();
    }

    public static Path getLoadersDir() {
        return LOADERS_DIR;
    }

    public static Path getCacheDir() {
        return CACHE_DIR;
    }

    public static Path getRegistryFile() {
        return REGISTRY_FILE;
    }

    public static synchronized List<InstalledLoader> getInstalledLoaders() {
        return new ArrayList<>(installed);
    }

    public static synchronized InstalledLoader find(String loaderName, String mcVersion) {
        for (InstalledLoader l : installed) {
            if (l.getLoaderName().equalsIgnoreCase(loaderName)
                    && l.getMcVersion().equalsIgnoreCase(mcVersion)) {
                return l;
            }
        }
        return null;
    }

    public static synchronized void register(InstalledLoader loader) {
        installed.removeIf(l -> l.getLoaderName().equalsIgnoreCase(loader.getLoaderName())
                && l.getMcVersion().equalsIgnoreCase(loader.getMcVersion()));
        installed.add(loader);
        save();
    }

    public static synchronized boolean unregister(String loaderName, String mcVersion) {
        boolean removed = installed.removeIf(l -> l.getLoaderName().equalsIgnoreCase(loaderName)
                && l.getMcVersion().equalsIgnoreCase(mcVersion));
        if (removed) {
            save();
        }
        return removed;
    }

    public static synchronized void refresh() {
        load();
    }

    private static synchronized void load() {
        installed.clear();
        try {
            if (Files.exists(REGISTRY_FILE)) {
                String json = Files.readString(REGISTRY_FILE, StandardCharsets.UTF_8);
                List<InstalledLoader> loaded = GSON.fromJson(json, new TypeToken<List<InstalledLoader>>() {
                }.getType());
                if (loaded != null) {
                    installed.addAll(loaded);
                    NeoKitLogger.info("Loaded " + loaded.size() + " installed loaders");
                }
            }
        } catch (Exception e) {
            NeoKitLogger.error("Failed to load loader registry", e);
        }
    }

    public static synchronized void save() {
        try {
            Files.createDirectories(LOADERS_DIR);
            Files.writeString(REGISTRY_FILE, GSON.toJson(installed), StandardCharsets.UTF_8);
        } catch (IOException e) {
            NeoKitLogger.error("Failed to save loader registry", e);
        }
    }

    public static String readCache(String url) {
        try {
            Path file = cacheFileFor(url);
            if (Files.exists(file)) {
                return Files.readString(file, StandardCharsets.UTF_8);
            }
        } catch (Exception e) {
            NeoKitLogger.warning("Failed to read loader cache for " + url);
        }
        return null;
    }

    public static void writeCache(String url, String body) {
        try {
            Files.createDirectories(CACHE_DIR);
            Files.writeString(cacheFileFor(url), body, StandardCharsets.UTF_8);
        } catch (Exception e) {
            NeoKitLogger.warning("Failed to write loader cache for " + url);
        }
    }

    public static void clearCache() {
        try {
            if (Files.isDirectory(CACHE_DIR)) {
                try (var stream = Files.list(CACHE_DIR)) {
                    stream.forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (IOException ignored) {
                        }
                    });
                }
            }
        } catch (IOException e) {
            NeoKitLogger.warning("Failed to clear loader cache: " + e.getMessage());
        }
    }

    private static Path cacheFileFor(String url) {
        String hash = Integer.toHexString(url.hashCode());
        String safe = url.replaceAll("[^a-zA-Z0-9]", "_");
        if (safe.length() > 80) safe = safe.substring(0, 80);
        return CACHE_DIR.resolve(hash + "_" + safe + ".json");
    }
}
