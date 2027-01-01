package de.neokit.launcher.service;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.neokit.launcher.config.ConfigManager;
import de.neokit.launcher.loader.LoaderManager;
import de.neokit.launcher.modrinth.ModrinthApi;
import de.neokit.launcher.modrinth.ModrinthVersion;
import de.neokit.launcher.ui.SkinPreset;
import de.neokit.launcher.ui.SkinsManager;
import de.neokit.launcher.utils.NeoKitLogger;
import de.neokit.launcher.utils.SkinTextureValidator;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletionException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class OfflineSkinSupport {
    private static final String CUSTOM_SKIN_LOADER_PROJECT = "idMHQ4n2";
    private static final String MOD_FILE_NAME = "CustomSkinLoader.jar";
    private static final Pattern VALID_USERNAME = Pattern.compile("[A-Za-z0-9_]{1,16}");
    private static final Pattern LEGACY_MINECRAFT_VERSION = Pattern.compile("^1\\.(\\d+)(?:\\.|-|$)");

    private OfflineSkinSupport() {
    }

    public static String prepareForLaunch(String selectedVersionId, String authMode, Path minecraftDirectory)
            throws Exception {
        return prepareForLaunch(selectedVersionId, authMode, minecraftDirectory, true);
    }

    public static String prepareForLaunch(String selectedVersionId, String authMode, Path minecraftDirectory,
                                          boolean offlineSkinEnabled)
            throws Exception {
        if (!offlineSkinEnabled || !"offline".equalsIgnoreCase(authMode)) {
            removeManagedSkinMod(selectedVersionId, minecraftDirectory);
            return selectedVersionId;
        }

        SkinPreset selectedSkin = SkinsManager.getCurrentSkin();
        if (selectedSkin.isBuiltIn()) {
            removeManagedSkinMod(selectedVersionId, minecraftDirectory);
            return selectedVersionId;
        }

        Path skinFile = localSkinFile(selectedSkin);
        if (skinFile == null) {
            removeManagedSkinMod(selectedVersionId, minecraftDirectory);
            return selectedVersionId;
        }
        SkinTextureValidator.validate(skinFile);

        String username = ConfigManager.getUsername();
        if (username == null || !VALID_USERNAME.matcher(username).matches()) {
            throw new IOException("Set a valid offline player name (1-16 letters, numbers, or underscores) before using a local skin.");
        }

        if (selectedVersionId.endsWith("-OptiFine")) {
            throw new IOException("Offline skin support needs a Forge/Fabric profile and cannot use the standalone OptiFine profile. Select the base Minecraft version instead.");
        }

        String loader = LoaderManager.getLoaderNameFromVersion(selectedVersionId);
        String minecraftVersion = loader == null
                ? selectedVersionId
                : LoaderManager.getBaseVersionFromLoaderVersion(selectedVersionId);
        String loaderVersionId = loader == null ? null : selectedVersionId;

        if (loader == null && LoaderManager.isLoaderVersion(selectedVersionId, minecraftDirectory)) {
            ExternalLoaderProfile profile = readExternalLoaderProfile(selectedVersionId, minecraftDirectory);
            if (profile == null) {
                throw new IOException("Could not identify the loader or Minecraft version for this profile.");
            }
            loader = profile.loader();
            minecraftVersion = profile.minecraftVersion();
            loaderVersionId = selectedVersionId;
        }
        if (loader == null && ConfigManager.isOptifineEnabled()) {
            throw new IOException("Offline skin support requires a separate Forge/Fabric profile and cannot be combined with the standalone OptiFine option. Disable OptiFine and launch the base version.");
        }

        List<String> loaderChoices = loader == null ? preferredLoaderOrder(minecraftVersion) : List.of(loader);
        ModrinthVersion compatibleVersion = null;
        String selectedLoader = loader;
        boolean modAlreadyInstalled = loaderVersionId != null
                && Files.isRegularFile(modPath(minecraftDirectory, loaderVersionId));

        if (!modAlreadyInstalled) {
            for (String candidateLoader : loaderChoices) {
                if (loader == null) {
                    String existingVersionId = minecraftVersion + "-" + candidateLoader;
                    if (LoaderManager.isInstalled(candidateLoader, minecraftVersion)
                            && Files.isRegularFile(modPath(minecraftDirectory, existingVersionId))) {
                        selectedLoader = candidateLoader;
                        loaderVersionId = existingVersionId;
                        modAlreadyInstalled = true;
                        break;
                    }
                }
                compatibleVersion = findCompatibleModVersion(candidateLoader, minecraftVersion);
                if (compatibleVersion != null) {
                    selectedLoader = candidateLoader;
                    break;
                }
            }
        }
        if (!modAlreadyInstalled && compatibleVersion == null) {
            throw new IOException("No CustomSkinLoader build is available for Minecraft " + minecraftVersion
                    + " with a loader supported by NeoKit (Forge, Fabric, Quilt, or an existing NeoForge profile).");
        }

        if (loaderVersionId == null) {
            loaderVersionId = LoaderManager.prepareLoaderVersion(minecraftVersion, selectedLoader, minecraftDirectory);
        }
        Path versionModsDirectory = minecraftDirectory.resolve("versions").resolve(loaderVersionId).resolve("mods");
        Files.createDirectories(versionModsDirectory);

        Path modPath = versionModsDirectory.resolve(MOD_FILE_NAME);
        if (!modAlreadyInstalled) {
            List<ModrinthVersion.ModFile> files = compatibleVersion.getFiles();
            ModrinthVersion.ModFile modFile = files.stream()
                    .filter(ModrinthVersion.ModFile::isPrimary)
                    .findFirst()
                    .orElse(files.isEmpty() ? null : files.get(0));
            if (modFile == null || modFile.getUrl() == null || modFile.getUrl().isBlank()) {
                throw new IOException("The compatible CustomSkinLoader release has no downloadable file.");
            }
            Map<String, String> hashes = modFile.getHashes();
            String sha1 = hashes == null ? null : hashes.get("sha1");
            if (sha1 == null || !sha1.matches("[0-9a-fA-F]{40}")) {
                throw new IOException("The CustomSkinLoader download did not include a valid SHA-1 checksum.");
            }

            boolean downloaded;
            try {
                downloaded = ModrinthApi.downloadFile(modFile.getUrl(), modPath, null, sha1).join();
            } catch (CompletionException e) {
                throw new IOException("Could not download CustomSkinLoader.", e.getCause() == null ? e : e.getCause());
            }
            if (!downloaded) {
                throw new IOException("Could not download or verify CustomSkinLoader.");
            }
        }

        Path localSkinDirectory = minecraftDirectory.resolve("CustomSkinLoader")
                .resolve("LocalSkin").resolve("skins");
        Files.createDirectories(localSkinDirectory);
        Path targetSkin = localSkinDirectory.resolve(username + ".png");
        Files.copy(skinFile, targetSkin, StandardCopyOption.REPLACE_EXISTING);

        NeoKitLogger.info("Prepared offline skin support for " + username + " using "
                + selectedLoader + " on Minecraft " + minecraftVersion);
        return loaderVersionId;
    }

    static List<String> preferredLoaderOrder(String minecraftVersion) {
        Matcher matcher = LEGACY_MINECRAFT_VERSION.matcher(minecraftVersion);
        if (matcher.find()) {
            try {
                if (Integer.parseInt(matcher.group(1)) <= 13) {
                    return List.of("forge", "neoforge", "fabric", "quilt");
                }
            } catch (NumberFormatException ignored) {
                // Fall through to the modern loader preference.
            }
        }
        return List.of("fabric", "quilt", "forge", "neoforge");
    }

    private static Path localSkinFile(SkinPreset preset) throws IOException {
        String textureUrl = preset.getTextureUrl();
        if (textureUrl == null || textureUrl.isBlank()) {
            return null;
        }
        if (textureUrl.startsWith("http://") || textureUrl.startsWith("https://")) {
            return null;
        }
        try {
            Path file = Path.of(textureUrl);
            if (Files.isRegularFile(file)) {
                return file;
            }
            if (preset.getId() != null && preset.getId().startsWith("custom_")) {
                throw new IOException("The selected imported skin file is missing: " + file);
            }
            return null;
        } catch (InvalidPathException e) {
            throw new IOException("The selected custom skin has an invalid local file path.", e);
        }
    }

    private static Path modPath(Path minecraftDirectory, String versionId) {
        return minecraftDirectory.resolve("versions").resolve(versionId).resolve("mods").resolve(MOD_FILE_NAME);
    }

    private static void removeManagedSkinMod(String versionId, Path minecraftDirectory) throws IOException {
        if (versionId == null || versionId.isBlank()) {
            return;
        }
        Files.deleteIfExists(modPath(minecraftDirectory, versionId));
    }

    static ExternalLoaderProfile readExternalLoaderProfile(String versionId, Path minecraftDirectory)
            throws IOException {
        Path versionJsonPath = minecraftDirectory.resolve("versions").resolve(versionId).resolve(versionId + ".json");
        if (!Files.isRegularFile(versionJsonPath)) {
            return null;
        }

        JsonObject profile;
        try {
            profile = JsonParser.parseString(Files.readString(versionJsonPath)).getAsJsonObject();
        } catch (RuntimeException e) {
            throw new IOException("The selected mod-loader profile contains invalid version metadata.", e);
        }
        if (!profile.has("inheritsFrom") || profile.get("inheritsFrom").getAsString().isBlank()) {
            return null;
        }

        String mainClass = profile.has("mainClass") ? profile.get("mainClass").getAsString().toLowerCase() : "";
        StringBuilder libraries = new StringBuilder();
        if (profile.has("libraries") && profile.get("libraries").isJsonArray()) {
            for (JsonElement element : profile.getAsJsonArray("libraries")) {
                if (element.isJsonObject() && element.getAsJsonObject().has("name")) {
                    libraries.append(element.getAsJsonObject().get("name").getAsString().toLowerCase()).append('\n');
                }
            }
        }
        String libraryNames = libraries.toString();
        String loader;
        if (libraryNames.contains("net.neoforged:neoforge")) {
            loader = "neoforge";
        } else if (mainClass.contains("fabric") || libraryNames.contains("net.fabricmc:fabric-loader")) {
            loader = "fabric";
        } else if (mainClass.contains("quilt") || libraryNames.contains("org.quiltmc:quilt-loader")) {
            loader = "quilt";
        } else if (mainClass.contains("forge") || mainClass.contains("modlauncher")
                || libraryNames.contains("net.minecraftforge:forge")) {
            loader = "forge";
        } else {
            return null;
        }
        return new ExternalLoaderProfile(profile.get("inheritsFrom").getAsString(), loader);
    }

    record ExternalLoaderProfile(String minecraftVersion, String loader) {}

    private static ModrinthVersion findCompatibleModVersion(String loader, String minecraftVersion) throws IOException {
        List<ModrinthVersion> versions;
        try {
            versions = ModrinthApi.getProjectVersions(CUSTOM_SKIN_LOADER_PROJECT, loader, minecraftVersion).join();
        } catch (CompletionException e) {
            throw new IOException("Could not check CustomSkinLoader compatibility.", e.getCause() == null ? e : e.getCause());
        }

        return versions.stream()
                .filter(version -> version.getLoaders().stream().anyMatch(loader::equalsIgnoreCase))
                .filter(version -> version.getGameVersions().contains(minecraftVersion))
                .findFirst()
                .orElse(null);
    }

}
