package de.neokit.launcher.ui;

import de.neokit.launcher.config.ConfigManager;
import de.neokit.launcher.utils.NeoKitLogger;
import de.neokit.launcher.utils.PlatformPaths;
import de.neokit.launcher.utils.SkinTextureValidator;

import java.awt.Color;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.InvalidPathException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

public class SkinsManager {
    public static final String NO_SKIN_ID = "none";

    private static final Path SKINS_DIR = PlatformPaths.getDataDirectory("skins");
    private static final Path SKINS_FILE = SKINS_DIR.resolve("presets.json");
    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .registerTypeAdapter(Color.class, new SkinColorTypeAdapter())
            .create();
    private static final List<SkinPreset> customPresets = new ArrayList<>();
    private static final List<SkinPreset> builtInPresets = new ArrayList<>();

    static {
        builtInPresets.add(new SkinPreset("steve", "Steve", "The classic Minecraft skin", "steve", new Color(0x00AAAA), true, SkinPreset.ModelType.CLASSIC));
        builtInPresets.add(new SkinPreset("alex", "Alex", "The slim-armed default skin", "alex", new Color(0x00CC44), true, SkinPreset.ModelType.SLIM));
        builtInPresets.add(new SkinPreset(NO_SKIN_ID, "No Skin", "Play without a custom or imported skin", "", new Color(0x6B7280), true, SkinPreset.ModelType.CLASSIC));
        builtInPresets.add(new SkinPreset("herobrine", "Herobrine", "The mysterious legend", "herobrine", new Color(0xCC0000), true, SkinPreset.ModelType.CLASSIC));
        builtInPresets.add(new SkinPreset("enderman", "Enderman", "A dark creature from the End", "enderman", new Color(0x1A1A2E), true, SkinPreset.ModelType.CLASSIC));
        builtInPresets.add(new SkinPreset("creeper", "Creeper", "The iconic green explosive", "creeper", new Color(0x00CC00), true, SkinPreset.ModelType.CLASSIC));
        builtInPresets.add(new SkinPreset("skeleton", "Skeleton", "A bony undead archer", "skeleton", new Color(0xCCCCCC), true, SkinPreset.ModelType.CLASSIC));
        builtInPresets.add(new SkinPreset("zombie", "Zombie", "The classic undead mob", "zombie", new Color(0x00AA00), true, SkinPreset.ModelType.CLASSIC));
        builtInPresets.add(new SkinPreset("blaze", "Blaze", "A fiery Nether guardian", "blaze", new Color(0xFF8800), true, SkinPreset.ModelType.CLASSIC));
        loadCustomPresets();
    }

    private static void loadCustomPresets() {
        try {
            if (Files.exists(SKINS_FILE)) {
                String json = Files.readString(SKINS_FILE, StandardCharsets.UTF_8);
                List<SkinPreset> loaded = GSON.fromJson(json, new TypeToken<List<SkinPreset>>(){}.getType());
                if (loaded != null) {
                    customPresets.clear();
                    customPresets.addAll(loaded);
                }
            }
        } catch (Exception e) {
            NeoKitLogger.error("Failed to load skin presets", e);
        }
    }

    private static void saveCustomPresets() throws IOException {
        Files.createDirectories(SKINS_DIR);
        String json = GSON.toJson(customPresets);
        Files.writeString(SKINS_FILE, json, StandardCharsets.UTF_8);
    }

    public static List<SkinPreset> getAllPresets() {
        List<SkinPreset> all = new ArrayList<>(builtInPresets);
        all.addAll(customPresets);
        return all;
    }

    public static List<SkinPreset> getBuiltInPresets() {
        return new ArrayList<>(builtInPresets);
    }

    public static List<SkinPreset> getCustomPresets() {
        return new ArrayList<>(customPresets);
    }

    public static SkinPreset getPresetById(String id) {
        if ("account".equals(id)) {
            SkinPreset account = getAccountSkin();
            if (account != null) return account;
        }
        return getAllPresets().stream()
                .filter(p -> p.getId().equals(id))
                .findFirst()
                .orElse(builtInPresets.get(0));
    }

    public static SkinPreset getCurrentSkin() {
        return getPresetById(ConfigManager.getCurrentSkinId());
    }

    public static void setCurrentSkin(String skinId) {
        ConfigManager.setCurrentSkinId(skinId);
    }

    public static SkinPreset getAccountSkin() {
        String skinUrl = ConfigManager.getSkinUrl();
        if (skinUrl != null && !skinUrl.isEmpty()) {
            SkinPreset preset = new SkinPreset("account", "My Account Skin", "Your Minecraft account skin", skinUrl, new Color(0x7C3AED), false);
            String username = ConfigManager.getUsername();
            if (username != null && (username.equalsIgnoreCase("Alex") || username.equalsIgnoreCase("Noogat") || username.equalsIgnoreCase("Maken"))) {
                preset.setModelType(SkinPreset.ModelType.SLIM);
            }
            return preset;
        }
        return null;
    }

    public static boolean hasAccountSkin() {
        return getAccountSkin() != null;
    }

    public static String importLocalSkin(String sourcePath, String name, String description, SkinPreset.ModelType modelType) throws IOException {
        Path src = Paths.get(sourcePath);
        if (!Files.isRegularFile(src)) {
            throw new IOException("File not found: " + sourcePath);
        }
        SkinTextureValidator.validate(src);
        Files.createDirectories(SKINS_DIR);
        String id = "custom_" + UUID.randomUUID();
        Path dest = SKINS_DIR.resolve(id + ".png");
        Files.copy(src, dest);
        Color color = new Color(
                (int) (Math.random() * 180) + 40,
                (int) (Math.random() * 180) + 40,
                (int) (Math.random() * 180) + 40
        );
        SkinPreset preset = new SkinPreset(id, name, description, dest.toAbsolutePath().toString(), color, false, modelType);
        customPresets.add(preset);
        try {
            saveCustomPresets();
        } catch (IOException e) {
            customPresets.remove(preset);
            Files.deleteIfExists(dest);
            throw e;
        }
        return dest.toAbsolutePath().toString();
    }

    public static boolean removeCustomPreset(String id) {
        SkinPreset removedPreset = customPresets.stream()
                .filter(p -> p.getId().equals(id))
                .findFirst()
                .orElse(null);
        boolean removed = customPresets.removeIf(p -> p.getId().equals(id));
        if (removed) {
            try {
                saveCustomPresets();
            } catch (IOException e) {
                customPresets.add(removedPreset);
                NeoKitLogger.error("Failed to save skin preset removal", e);
                return false;
            }
            if (removedPreset != null && removedPreset.getTextureUrl() != null) {
                try {
                    Path image = Paths.get(removedPreset.getTextureUrl()).toAbsolutePath().normalize();
                    if (image.startsWith(SKINS_DIR.toAbsolutePath().normalize())) {
                        Files.deleteIfExists(image);
                    }
                } catch (IOException | InvalidPathException e) {
                    NeoKitLogger.error("Failed to delete imported skin texture", e);
                }
            }
        }
        return removed;
    }

    public static void refreshPresets() {
        customPresets.clear();
        loadCustomPresets();
    }
}
