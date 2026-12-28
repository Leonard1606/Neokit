package de.neokit.launcher.ui;

import de.neokit.launcher.config.ConfigManager;
import de.neokit.launcher.utils.NeoKitLogger;
import de.neokit.launcher.utils.PlatformPaths;

import java.awt.Color;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

public class SkinsManager {
    private static final Path SKINS_DIR = PlatformPaths.getDataDirectory("skins");
    private static final Path SKINS_FILE = SKINS_DIR.resolve("presets.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final List<SkinPreset> customPresets = new ArrayList<>();
    private static final List<SkinPreset> builtInPresets = new ArrayList<>();

    static {
        builtInPresets.add(new SkinPreset("steve", "Steve", "The classic Minecraft skin", "steve", new Color(0x00AAAA), true, SkinPreset.ModelType.CLASSIC));
        builtInPresets.add(new SkinPreset("alex", "Alex", "The slim-armed default skin", "alex", new Color(0x00CC44), true, SkinPreset.ModelType.SLIM));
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

    private static void saveCustomPresets() {
        try {
            Files.createDirectories(SKINS_DIR);
            String json = GSON.toJson(customPresets);
            Files.writeString(SKINS_FILE, json, StandardCharsets.UTF_8);
        } catch (IOException e) {
            NeoKitLogger.error("Failed to save skin presets", e);
        }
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

    public static boolean addCustomPreset(String name, String description, String textureUrl, SkinPreset.ModelType modelType) {
        String id = "custom_" + System.currentTimeMillis();
        Color color = new Color(
            (int)(Math.random() * 180) + 40,
            (int)(Math.random() * 180) + 40,
            (int)(Math.random() * 180) + 40
        );
        SkinPreset preset = new SkinPreset(id, name, description, textureUrl, color, false, modelType);
        customPresets.add(preset);
        saveCustomPresets();
        return true;
    }

    public static String importLocalSkin(String sourcePath, String name, String description, SkinPreset.ModelType modelType) throws IOException {
        Path src = Paths.get(sourcePath);
        if (!Files.exists(src)) {
            throw new IOException("File not found: " + sourcePath);
        }
        Files.createDirectories(SKINS_DIR);
        String ext = ".png";
        String fileName = src.getFileName().toString();
        int dotIdx = fileName.lastIndexOf('.');
        if (dotIdx > 0) {
            ext = fileName.substring(dotIdx);
        }
        String destName = "custom_" + System.currentTimeMillis() + ext;
        Path dest = SKINS_DIR.resolve(destName);
        Files.copy(src, dest);
        addCustomPreset(name, description, dest.toAbsolutePath().toString(), modelType);
        return dest.toAbsolutePath().toString();
    }

    public static boolean removeCustomPreset(String id) {
        boolean removed = customPresets.removeIf(p -> p.getId().equals(id));
        if (removed) {
            saveCustomPresets();
        }
        return removed;
    }

    public static void refreshPresets() {
        customPresets.clear();
        loadCustomPresets();
    }
}
