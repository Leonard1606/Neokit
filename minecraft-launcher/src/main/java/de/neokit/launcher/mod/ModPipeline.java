package de.neokit.launcher.mod;

import de.neokit.launcher.config.ConfigManager;
import de.neokit.launcher.service.InstallerCallbacks;
import de.neokit.launcher.utils.DownloadUtils;
import de.neokit.launcher.utils.NeoKitLogger;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Verbesserte Mod-Pipeline:
 * Stage 1: Quelle validieren (Endung, Meta, Hash)
 * Stage 2: Loader-Typ bestimmen
 * Stage 3: Zielverzeichnis vorbereiten
 * Stage 4: Kompatibilität prüfen (MC-Version, Abhängigkeiten, Konflikte)
 * Stage 5: Installation + Registrierung
 * Stage 6 (OptiFine): Erkennung und Delegation an den OptiFine-Flow
 */
public class ModPipeline {

    public static class ModInstallException extends Exception {
        public ModInstallException(String message) {
            super(message);
        }
    }

    public static class InstallResult {
        private final List<String> warnings = new ArrayList<>();
        private final List<String> errors = new ArrayList<>();
        private String fileName = "";
        private ModMeta meta;

        public void addWarning(String w) { warnings.add(w); }
        public void addError(String e) { errors.add(e); }
        public boolean hasErrors() { return !errors.isEmpty(); }
        public boolean hasWarnings() { return !warnings.isEmpty(); }
        public List<String> getWarnings() { return warnings; }
        public List<String> getErrors() { return errors; }
        public String getFileName() { return fileName; }
        public void setFileName(String fileName) { this.fileName = fileName == null ? "" : fileName; }
        public ModMeta getMeta() { return meta; }
        public void setMeta(ModMeta meta) { this.meta = meta; }
    }

    private ModPipeline() {}

    /** Stage 1+2: Validiert eine Quell-Datei und bestimmt Loader + Meta. */
    public static ModMeta readSource(Path file) throws ModInstallException {
        return readSource(file, InstallerCallbacks.NONE);
    }

    public static ModMeta readSource(Path file, InstallerCallbacks callbacks) throws ModInstallException {
        callbacks.checkCancelled();
        if (file == null || !Files.exists(file)) {
            throw new ModInstallException("Die Datei wurde nicht gefunden.");
        }
        String lower = file.getFileName().toString().toLowerCase(Locale.ROOT);
        if (!lower.endsWith(".jar") && !lower.endsWith(".zip")) {
            throw new ModInstallException("Ungültiges Dateiformat: " + file.getFileName()
                    + ".\nEs werden nur .jar- oder .zip-Dateien unterstützt.");
        }
        callbacks.onStart("Reading mod metadata...");
        ModMeta meta = ModMetaReader.readMeta(file);
        callbacks.checkCancelled();
        if (meta == null) {
            throw new ModInstallException("In \"" + file.getFileName()
                    + "\" wurden keine Mod-Metadaten erkannt.\n"
                    + "Die Datei ist vermutlich keine installierbare Mod (mods.toml / fabric.mod.json / quilt.mod.json / mcmod.info fehlen).");
        }
        NeoKitLogger.info("Mod-Quelle validiert: " + meta.displaySummary() + " (" + file.getFileName() + ")");
        return meta;
    }

    /** Stage 3: Zielordner vorbereiten, Schreibrechte prüfen, temporäre Dateien entfernen. */
    public static void prepareTarget(Path modsDir) throws ModInstallException {
        try {
            Files.createDirectories(modsDir);
        } catch (IOException e) {
            throw new ModInstallException("Mod-Ordner konnte nicht erstellt werden:\n" + modsDir);
        }
        Path probe;
        try {
            probe = Files.createTempFile(modsDir, ".neokit-write-test-", ".tmp");
            Files.deleteIfExists(probe);
        } catch (IOException e) {
            throw new ModInstallException("Keine Schreibrechte für den Mod-Ordner:\n" + modsDir);
        }
        try (var stream = Files.list(modsDir)) {
            List<Path> temp = new ArrayList<>();
            stream.filter(p -> p.getFileName().toString().endsWith(".part")).forEach(temp::add);
            for (Path p : temp) {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException ignored) {}
            }
        } catch (IOException ignored) {}
        NeoKitLogger.info("Zielverzeichnis vorbereitet: " + modsDir);
    }

    /** Stage 4: Kompatibilitätsprüfung gegen MC-Version, Loader, Abhängigkeiten und Konflikte. */
    public static InstallResult checkCompatibility(ModMeta meta, String mcVersion, Path targetModsDir, Path globalModsDir) {
        InstallResult result = new InstallResult();
        result.setMeta(meta);

        if (meta.getMinecraftVersionRange() != null && !meta.getMinecraftVersionRange().isEmpty()
                && mcVersion != null && !mcVersion.isEmpty()) {
            if (!ModMetaReader.isVersionInRange(mcVersion, meta.getMinecraftVersionRange())) {
                result.addError("Die Mod verlangt Minecraft " + meta.getMinecraftVersionRange()
                        + ", die Zielversion ist aber " + mcVersion + ".");
            }
        }

        for (String incompat : meta.getIncompatibleWith()) {
            ModRegistry.Entry conflict = findByModIdInAny(targetModsDir, globalModsDir, incompat);
            if (conflict != null) {
                result.addError("Konflikt erkannt: Die Mod ist inkompatibel mit \"" + incompat
                        + "\" (installiert als " + conflict.getFileName() + ").");
            }
        }

        for (String req : meta.getRequiredMods()) {
            ModRegistry.Entry existing = findByModIdInAny(targetModsDir, globalModsDir, req);
            if (existing == null) {
                result.addWarning("Abhängigkeit \"" + req + "\" ist nicht als eigene Mod installiert "
                        + "(z. B. Fabric API, CLOTH Config). Die Mod funktioniert eventuell trotzdem.");
            }
        }

        ModRegistry.Entry sameMod = ModRegistry.findByModId(targetModsDir, meta.getModId());
        if (sameMod != null && !sameMod.getFileName().isEmpty()) {
            result.addWarning("Eine Version von \"" + meta.getName() + "\" ist bereits installiert ("
                    + sameMod.getFileName() + "). Sie wird ersetzt.");
        }

        if (meta.isOptifineInstaller()) {
            result.addError("Das ist ein OptiFine-Installer. OptiFine wird über den OptiFine-Flow installiert "
                    + "(patched Version wird automatisch erstellt), nicht als normale Mod kopiert.");
        }
        return result;
    }

    /** Stage 5: Vollständige lokale Installation (validieren -> kompatibilität -> kopieren -> registrieren). */
    public static InstallResult installLocal(Path sourceFile, Path targetModsDir, String mcVersion)
            throws ModInstallException {
        return installLocal(sourceFile, targetModsDir, mcVersion, InstallerCallbacks.NONE);
    }

    public static InstallResult installLocal(Path sourceFile, Path targetModsDir, String mcVersion,
                                             InstallerCallbacks callbacks) throws ModInstallException {
        ModMeta meta = readSource(sourceFile, callbacks);
        if (meta.isOptifine() && meta.isOptifineInstaller()) {
            throw new ModInstallException("Das ist ein OptiFine-Installer (erkannt an optifine/Installer.class).\n"
                    + "Bitte OptiFine über den OptiFine-Button installieren – die gepatchte Version wird automatisch erstellt.");
        }

        callbacks.checkCancelled();
        callbacks.onStart("Preparing the selected mods folder...");
        prepareTarget(targetModsDir);
        Path globalMods = globalModsDir();
        callbacks.onStart("Checking mod compatibility...");
        InstallResult result = checkCompatibility(meta, mcVersion, targetModsDir, globalMods);
        if (result.hasErrors()) {
            throw new ModInstallException(result.getErrors().get(0));
        }

        String fileName = targetFileName(sourceFile, meta);
        Path target = targetModsDir.resolve(fileName);
        callbacks.checkCancelled();
        copyToTarget(sourceFile, target, callbacks);

        callbacks.checkCancelled();
        ModRegistry.Entry entry = buildEntry(target, meta, ModRegistry.SOURCE_LOCAL, null);
        ModRegistry.addOrUpdate(targetModsDir, entry);
        result.setFileName(fileName);

        NeoKitLogger.info("Mod installiert: " + meta.displaySummary() + " -> " + target
                + " (SHA-256: " + entry.getSha256() + ")");
        return result;
    }

    /** Stage 5b: Registriert eine bereits heruntergeladene Datei (Modrinth) inkl. Kompatibilitätswarnungen. */
    public static InstallResult registerDownloaded(Path file, Path targetModsDir, String mcVersion,
                                                   String source, String primaryUrl) throws ModInstallException {
        if (file == null || !Files.exists(file)) {
            throw new ModInstallException("Die heruntergeladene Datei wurde nicht gefunden: " + file);
        }
        prepareTarget(targetModsDir);
        ModMeta meta = ModMetaReader.readMeta(file);
        boolean metadataUnknown = meta == null;
        if (meta == null) {
            meta = new ModMeta();
            String name = file.getFileName().toString().replaceAll("\\.jar$", "");
            meta.setModId(name.toLowerCase(Locale.ROOT));
            meta.setName(name);
            meta.addLoader(ModMeta.LOADER_UNKNOWN);
        }

        Path globalMods = globalModsDir();
        InstallResult result = checkCompatibility(meta, mcVersion, targetModsDir, globalMods);
        if (metadataUnknown) {
            result.addWarning("Mod-Metadaten konnten nicht erkannt werden. Loader und Minecraft-Kompatibilität sind Unknown.");
        }
        result.getErrors().forEach(e -> NeoKitLogger.warning("Modrinth-Installationshinweis: " + e));

        ModRegistry.Entry entry = buildEntry(file, meta, source, primaryUrl);
        ModRegistry.addOrUpdate(targetModsDir, entry);
        result.setFileName(file.getFileName().toString());

        NeoKitLogger.info("Mod registriert: " + meta.displaySummary() + " (" + source + ", SHA-256: " + entry.getSha256() + ")");
        return result;
    }

    public static boolean isOptifineFile(Path file) {
        ModMeta meta = ModMetaReader.readMeta(file);
        return meta != null && meta.isOptifine();
    }

    public static String baseMinecraftVersion(String versionId) {
        if (versionId == null) return "";
        String id = versionId;
        int idx = id.indexOf('-');
        if (idx >= 0) id = id.substring(0, idx);
        if (id.matches("\\d+(\\.\\d+)+")) return id;
        return versionId.trim();
    }

    private static String targetFileName(Path sourceFile, ModMeta meta) {
        String original = sourceFile.getFileName().toString();
        if (original.toLowerCase(Locale.ROOT).endsWith(".jar")) return original;
        if (original.toLowerCase(Locale.ROOT).endsWith(".zip")) {
            String base = original.substring(0, original.length() - 4);
            if (!meta.getVersion().isEmpty()) return base + "-" + meta.getVersion() + ".jar";
            return base + ".jar";
        }
        return original;
    }

    static void copyToTarget(Path sourceFile, Path target, InstallerCallbacks callbacks)
            throws ModInstallException {
        String lower = sourceFile.getFileName().toString().toLowerCase(Locale.ROOT);
        Path staged = target.resolveSibling(target.getFileName() + ".part");
        boolean committed = false;
        try {
            Files.deleteIfExists(staged);
            if (lower.endsWith(".zip")) {
                extractFirstJar(sourceFile, staged, callbacks);
            } else {
                copyFile(sourceFile, staged, callbacks);
            }
            callbacks.checkCancelled();
            Files.move(staged, target, StandardCopyOption.REPLACE_EXISTING);
            committed = true;
        } catch (IOException e) {
            throw new ModInstallException("Die Mod-Datei konnte nicht in den Mod-Ordner kopiert werden:\n"
                    + target + "\n" + e.getMessage());
        } finally {
            if (!committed) {
                try {
                    Files.deleteIfExists(staged);
                } catch (IOException e) {
                    NeoKitLogger.warning("Could not remove incomplete mod file " + staged + ": " + e.getMessage());
                }
            }
        }
    }

    private static void copyFile(Path source, Path target, InstallerCallbacks callbacks) throws IOException {
        long total = Files.size(source);
        long copied = 0;
        try (var in = Files.newInputStream(source);
             var out = Files.newOutputStream(target)) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                callbacks.checkCancelled();
                out.write(buffer, 0, read);
                copied += read;
                if (!callbacks.onProgress(copied, total, "Copying " + source.getFileName() + "...")) {
                    callbacks.checkCancelled();
                }
            }
        }
    }

    private static void extractFirstJar(Path zipFile, Path target, InstallerCallbacks callbacks) throws IOException {
        try (ZipFile zip = new ZipFile(zipFile.toFile())) {
            var entries = zip.entries();
            while (entries.hasMoreElements()) {
                callbacks.checkCancelled();
                ZipEntry e = entries.nextElement();
                if (e.isDirectory()) continue;
                String name = e.getName();
                if (name.toLowerCase(Locale.ROOT).endsWith(".jar") && !name.contains("/")) {
                    try (InputStream is = zip.getInputStream(e)) {
                        long total = e.getSize();
                        long copied = 0;
                        try (var out = Files.newOutputStream(target)) {
                            byte[] buffer = new byte[8192];
                            int read;
                            while ((read = is.read(buffer)) != -1) {
                                callbacks.checkCancelled();
                                out.write(buffer, 0, read);
                                copied += read;
                                if (!callbacks.onProgress(copied, total, "Extracting " + zipFile.getFileName() + "...")) {
                                    callbacks.checkCancelled();
                                }
                            }
                        }
                    }
                    return;
                }
            }
        }
        throw new IOException("Keine .jar-Datei im ZIP-Archiv gefunden");
    }

    private static ModRegistry.Entry buildEntry(Path jarFile, ModMeta meta, String source, String primaryUrl) {
        ModRegistry.Entry entry = new ModRegistry.Entry();
        entry.setFileName(jarFile.getFileName().toString());
        entry.setModId(meta.getModId().isEmpty() ? "unknown" : meta.getModId());
        entry.setName(meta.getName().isEmpty() ? meta.getModId() : meta.getName());
        entry.setVersion(meta.getVersion());
        entry.setLoader(meta.getPrimaryLoader());
        entry.setMinecraftVersionRange(meta.getMinecraftVersionRange());
        entry.setSource(source);
        entry.setPrimaryUrl(primaryUrl == null ? "" : primaryUrl);
        entry.setInstalledAt(System.currentTimeMillis());
        try {
            entry.setSha256(DownloadUtils.sha256(jarFile));
        } catch (Exception e) {
            NeoKitLogger.warning("SHA-256 konnte nicht berechnet werden für " + jarFile.getFileName());
        }
        return entry;
    }

    private static Path globalModsDir() {
        String mcDir = ConfigManager.getMinecraftDirectory();
        if (mcDir == null || mcDir.isEmpty()) return null;
        return Paths.get(mcDir, "mods");
    }

    private static ModRegistry.Entry findByModIdInAny(Path targetModsDir, Path globalModsDir, String modId) {
        if (targetModsDir != null) {
            ModRegistry.Entry e = ModRegistry.findByModId(targetModsDir, modId);
            if (e != null) return e;
        }
        if (globalModsDir != null) {
            return ModRegistry.findByModId(globalModsDir, modId);
        }
        return null;
    }
}
