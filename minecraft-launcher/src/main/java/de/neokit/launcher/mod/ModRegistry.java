package de.neokit.launcher.mod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import de.neokit.launcher.utils.NeoKitLogger;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Persistente Registrierung installierter Mods pro Mods-Ordner.
 * Ablage: <modsDir>/neokit-mods.json
 */
public class ModRegistry {

    public static final String REGISTRY_FILE_NAME = "neokit-mods.json";

    public static final String SOURCE_MODRINTH = "modrinth";
    public static final String SOURCE_LOCAL = "local";
    public static final String SOURCE_IMPORTED = "imported";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Object LOCK = new Object();

    public static class Entry {
        private String fileName = "";
        private String modId = "";
        private String name = "";
        private String version = "";
        private String loader = "";
        private String minecraftVersionRange = "";
        private String source = "";
        private String primaryUrl = "";
        private String sha256 = "";
        private long installedAt = 0L;

        public String getFileName() { return fileName; }
        public void setFileName(String fileName) { this.fileName = fileName == null ? "" : fileName; }
        public String getModId() { return modId; }
        public void setModId(String modId) { this.modId = modId == null ? "" : modId; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name == null ? "" : name; }
        public String getVersion() { return version; }
        public void setVersion(String version) { this.version = version == null ? "" : version; }
        public String getLoader() { return loader; }
        public void setLoader(String loader) { this.loader = loader == null ? "" : loader; }
        public String getMinecraftVersionRange() { return minecraftVersionRange; }
        public void setMinecraftVersionRange(String range) { this.minecraftVersionRange = range == null ? "" : range; }
        public String getSource() { return source; }
        public void setSource(String source) { this.source = source == null ? "" : source; }
        public String getPrimaryUrl() { return primaryUrl; }
        public void setPrimaryUrl(String url) { this.primaryUrl = url == null ? "" : url; }
        public String getSha256() { return sha256; }
        public void setSha256(String sha256) { this.sha256 = sha256 == null ? "" : sha256; }
        public long getInstalledAt() { return installedAt; }
        public void setInstalledAt(long installedAt) { this.installedAt = installedAt; }
    }

    public static Path registryPath(Path modsDir) {
        return modsDir.resolve(REGISTRY_FILE_NAME);
    }

    public static List<Entry> load(Path modsDir) {
        synchronized (LOCK) {
            Path file = registryPath(modsDir);
            if (!Files.exists(file)) return new ArrayList<>();
            try {
                String json = Files.readString(file);
                Type type = new TypeToken<List<Entry>>() {}.getType();
                List<Entry> entries = GSON.fromJson(json, type);
                return entries != null ? entries : new ArrayList<>();
            } catch (Exception e) {
                NeoKitLogger.warning("Failed to read mod registry " + file + ": " + e.getMessage());
                return new ArrayList<>();
            }
        }
    }

    public static void save(Path modsDir, List<Entry> entries) {
        synchronized (LOCK) {
            try {
                Files.createDirectories(modsDir);
                Files.writeString(registryPath(modsDir), GSON.toJson(entries));
            } catch (IOException e) {
                NeoKitLogger.warning("Failed to write mod registry in " + modsDir + ": " + e.getMessage());
            }
        }
    }

    /** Fügt einen Eintrag hinzu bzw. ersetzt den Eintrag mit derselben modId. */
    public static Entry addOrUpdate(Path modsDir, Entry entry) {
        synchronized (LOCK) {
            List<Entry> entries = load(modsDir);
            entries.removeIf(e -> e.getModId().equals(entry.getModId()));
            entries.add(entry);
            save(modsDir, entries);
            return entry;
        }
    }

    public static void remove(Path modsDir, String fileName) {
        synchronized (LOCK) {
            List<Entry> entries = load(modsDir);
            boolean removed = entries.removeIf(e -> e.getFileName().equals(fileName));
            if (removed) {
                save(modsDir, entries);
            }
        }
    }

    public static Entry findByModId(Path modsDir, String modId) {
        for (Entry e : load(modsDir)) {
            if (e.getModId().equalsIgnoreCase(modId)) return e;
        }
        return null;
    }

    public static Entry findByFileName(Path modsDir, String fileName) {
        for (Entry e : load(modsDir)) {
            if (e.getFileName().equalsIgnoreCase(fileName)) return e;
        }
        return null;
    }

    /** Entfernt Registry-Einträge, deren Mod-Datei nicht mehr existiert. */
    public static void scanAndRepair(Path modsDir) {
        synchronized (LOCK) {
            if (!Files.exists(registryPath(modsDir))) return;
            List<Entry> entries = load(modsDir);
            boolean changed = false;
            List<Entry> kept = new ArrayList<>();
            for (Entry e : entries) {
                Path jar = modsDir.resolve(e.getFileName());
                if (e.getFileName().isEmpty() || Files.exists(jar)) {
                    kept.add(e);
                } else {
                    changed = true;
                }
            }
            if (changed) {
                save(modsDir, kept);
            }
        }
    }

    public static boolean hasRegistry(Path modsDir) {
        return Files.exists(registryPath(modsDir));
    }
}
