package de.neokit.launcher.launcher_core;

import de.neokit.launcher.utils.FileUtils;
import de.neokit.launcher.utils.NeoKitLogger;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.zip.*;

public class ResourcePackManager {

    private static final String PACK_NAME = "neokit-launcher-missing-sounds";
    private static final String PACK_FILE = PACK_NAME + ".zip";

    // Known missing sounds from various mods - defined as sound event -> OGG resource path
    private static final Map<String, String> SOUND_MAPPINGS = new LinkedHashMap<>();

    static {
        // Sulfur/Cube sounds
        SOUND_MAPPINGS.put("entity.sulfur_cube.absorb", "entity/sulfur_cube/absorb.ogg");
        SOUND_MAPPINGS.put("entity.sulfur_cube.bounce", "entity/sulfur_cube/bounce.ogg");
        SOUND_MAPPINGS.put("entity.sulfur_cube.death", "entity/sulfur_cube/death.ogg");
        SOUND_MAPPINGS.put("entity.sulfur_cube.eject", "entity/sulfur_cube/eject.ogg");
        SOUND_MAPPINGS.put("entity.sulfur_cube.hurt", "entity/sulfur_cube/hurt.ogg");
        SOUND_MAPPINGS.put("entity.sulfur_cube.jump", "entity/sulfur_cube/jump.ogg");
        SOUND_MAPPINGS.put("entity.sulfur_cube.regular.hit", "entity/sulfur_cube/regular/hit.ogg");
        SOUND_MAPPINGS.put("entity.sulfur_cube.regular.push", "entity/sulfur_cube/regular/push.ogg");
        SOUND_MAPPINGS.put("entity.sulfur_cube.bouncy.hit", "entity/sulfur_cube/bouncy/hit.ogg");
        SOUND_MAPPINGS.put("entity.sulfur_cube.bouncy.push", "entity/sulfur_cube/bouncy/push.ogg");
        SOUND_MAPPINGS.put("entity.sulfur_cube.slow_bouncy.hit", "entity/sulfur_cube/slow_bouncy/hit.ogg");
        SOUND_MAPPINGS.put("entity.sulfur_cube.slow_bouncy.push", "entity/sulfur_cube/slow_bouncy/push.ogg");
        SOUND_MAPPINGS.put("entity.sulfur_cube.slow_flat.hit", "entity/sulfur_cube/slow_flat/hit.ogg");
        SOUND_MAPPINGS.put("entity.sulfur_cube.slow_flat.push", "entity/sulfur_cube/slow_flat/push.ogg");
        SOUND_MAPPINGS.put("entity.sulfur_cube.fast_flat.hit", "entity/sulfur_cube/fast_flat/hit.ogg");
        SOUND_MAPPINGS.put("entity.sulfur_cube.fast_flat.push", "entity/sulfur_cube/fast_flat/push.ogg");
        SOUND_MAPPINGS.put("entity.sulfur_cube.light.hit", "entity/sulfur_cube/light/hit.ogg");
        SOUND_MAPPINGS.put("entity.sulfur_cube.light.push", "entity/sulfur_cube/light/push.ogg");
        SOUND_MAPPINGS.put("entity.sulfur_cube.fast_sliding.hit", "entity/sulfur_cube/fast_sliding/hit.ogg");
        SOUND_MAPPINGS.put("entity.sulfur_cube.fast_sliding.push", "entity/sulfur_cube/fast_sliding/push.ogg");
        SOUND_MAPPINGS.put("entity.sulfur_cube.slow_sliding.hit", "entity/sulfur_cube/slow_sliding/hit.ogg");
        SOUND_MAPPINGS.put("entity.sulfur_cube.slow_sliding.push", "entity/sulfur_cube/slow_sliding/push.ogg");
        SOUND_MAPPINGS.put("entity.sulfur_cube.sticky.hit", "entity/sulfur_cube/sticky/hit.ogg");
        SOUND_MAPPINGS.put("entity.sulfur_cube.sticky.push", "entity/sulfur_cube/sticky/push.ogg");
        SOUND_MAPPINGS.put("entity.sulfur_cube.high_resistance.hit", "entity/sulfur_cube/high_resistance/hit.ogg");
        SOUND_MAPPINGS.put("entity.sulfur_cube.high_resistance.push", "entity/sulfur_cube/high_resistance/push.ogg");
        SOUND_MAPPINGS.put("entity.sulfur_cube.explosive.hit", "entity/sulfur_cube/explosive/hit.ogg");
        SOUND_MAPPINGS.put("entity.sulfur_cube.explosive.push", "entity/sulfur_cube/explosive/push.ogg");
        SOUND_MAPPINGS.put("entity.sulfur_cube.hot.hit", "entity/sulfur_cube/hot/hit.ogg");
        SOUND_MAPPINGS.put("entity.sulfur_cube.hot.push", "entity/sulfur_cube/hot/push.ogg");
        SOUND_MAPPINGS.put("entity.sulfur_cube.squish", "entity/sulfur_cube/squish.ogg");
        
        // Potent Sulfur sounds
        SOUND_MAPPINGS.put("block.potent_sulfur.noxious_gas", "block/potent_sulfur/noxious_gas.ogg");
        SOUND_MAPPINGS.put("block.potent_sulfur.break", "block/potent_sulfur/break.ogg");
        SOUND_MAPPINGS.put("block.potent_sulfur.step", "block/potent_sulfur/step.ogg");
        SOUND_MAPPINGS.put("block.potent_sulfur.place", "block/potent_sulfur/place.ogg");
        SOUND_MAPPINGS.put("block.potent_sulfur.hit", "block/potent_sulfur/hit.ogg");
        SOUND_MAPPINGS.put("block.potent_sulfur.fall", "block/potent_sulfur/fall.ogg");
        SOUND_MAPPINGS.put("block.potent_sulfur.geyser_eruption", "block/potent_sulfur/geyser_eruption.ogg");
        SOUND_MAPPINGS.put("block.potent_sulfur.geyser_eruption_active", "block/potent_sulfur/geyser_eruption_active.ogg");
        SOUND_MAPPINGS.put("block.potent_sulfur.geyser_continuous_eruption", "block/potent_sulfur/geyser_continuous_eruption.ogg");
        SOUND_MAPPINGS.put("block.potent_sulfur.geyser_continuous_eruption_active", "block/potent_sulfur/geyser_continuous_eruption_active.ogg");
        
        // Sulfur block sounds
        SOUND_MAPPINGS.put("block.sulfur.break", "block/sulfur/break.ogg");
        SOUND_MAPPINGS.put("block.sulfur.step", "block/sulfur/step.ogg");
        SOUND_MAPPINGS.put("block.sulfur.place", "block/sulfur/place.ogg");
        SOUND_MAPPINGS.put("block.sulfur.hit", "block/sulfur/hit.ogg");
        SOUND_MAPPINGS.put("block.sulfur.fall", "block/sulfur/fall.ogg");
        SOUND_MAPPINGS.put("block.sulfur_spike.break", "block/sulfur_spike/break.ogg");
        SOUND_MAPPINGS.put("block.sulfur_spike.step", "block/sulfur_spike/step.ogg");
        SOUND_MAPPINGS.put("block.sulfur_spike.place", "block/sulfur_spike/place.ogg");
        SOUND_MAPPINGS.put("block.sulfur_spike.hit", "block/sulfur_spike/hit.ogg");
        SOUND_MAPPINGS.put("block.sulfur_spike.fall", "block/sulfur_spike/fall.ogg");
        SOUND_MAPPINGS.put("block.sulfur_spike.land", "block/sulfur_spike/land.ogg");
        SOUND_MAPPINGS.put("block.cinnabar.break", "block/cinnabar/break.ogg");
        SOUND_MAPPINGS.put("block.cinnabar.step", "block/cinnabar/step.ogg");
        SOUND_MAPPINGS.put("block.cinnabar.place", "block/cinnabar/place.ogg");
        SOUND_MAPPINGS.put("block.cinnabar.hit", "block/cinnabar/hit.ogg");
        SOUND_MAPPINGS.put("block.cinnabar.fall", "block/cinnabar/fall.ogg");
        
        // Small sulfur cube
        SOUND_MAPPINGS.put("entity.small_sulfur_cube.death", "entity/small_sulfur_cube/death.ogg");
        SOUND_MAPPINGS.put("entity.small_sulfur_cube.hurt", "entity/small_sulfur_cube/hurt.ogg");
        SOUND_MAPPINGS.put("entity.small_sulfur_cube.jump", "entity/small_sulfur_cube/jump.ogg");
        SOUND_MAPPINGS.put("entity.small_sulfur_cube.squish", "entity/small_sulfur_cube/squish.ogg");
        SOUND_MAPPINGS.put("entity.small_sulfur_cube.eat", "entity/small_sulfur_cube/eat.ogg");
        
        // Bucket sounds
        SOUND_MAPPINGS.put("item.bucket.empty_sulfur_cube", "item/bucket/empty_sulfur_cube.ogg");
        SOUND_MAPPINGS.put("item.bucket.fill_sulfur_cube", "item/bucket/fill_sulfur_cube.ogg");
        
        // Wolf armor
        SOUND_MAPPINGS.put("item.wolf_armor.break", "item/wolf_armor/break.ogg");
        SOUND_MAPPINGS.put("item.wolf_armor.crack", "item/wolf_armor/crack.ogg");
        SOUND_MAPPINGS.put("item.wolf_armor.damage", "item/wolf_armor/damage.ogg");
        SOUND_MAPPINGS.put("item.wolf_armor.repair", "item/wolf_armor/repair.ogg");
        
        // Saddle sounds
        SOUND_MAPPINGS.put("item.saddle.unequip", "item/saddle/unequip.ogg");
        SOUND_MAPPINGS.put("item.nautilus_saddle.equip", "item/nautilus_saddle_equip.ogg");
        SOUND_MAPPINGS.put("item.nautilus_saddle.underwater_equip", "item/nautilus_saddle_underwater_equip.ogg");
        
        // Mob effects
        SOUND_MAPPINGS.put("event.mob_effect.bad_omen", "event/mob_effect/bad_omen.ogg");
        SOUND_MAPPINGS.put("event.mob_effect.trial_omen", "event/mob_effect/trial_omen.ogg");
        SOUND_MAPPINGS.put("event.mob_effect.raid_omen", "event/mob_effect/raid_omen.ogg");
        
        // Wolf variants
        String[] wolfVariants = {"", "baby_", "puglin_", "sad_", "angry_", "grumpy_", "big_", "cute_"};
        String[] wolfSounds = {"ambient", "death", "growl", "hurt", "pant", "whine", "step"};
        
        for (String variant : wolfVariants) {
            for (String sound : wolfSounds) {
                if (variant.equals("") && sound.equals("ambient")) continue; // vanilla wolf.ambient exists
                String key = "entity.wolf_" + variant + sound;
                key = key.replace("wolf__", "wolf_");
                SOUND_MAPPINGS.put(key, "entity/wolf_" + variant + sound + ".ogg");
            }
        }
        
        // Other entities
        SOUND_MAPPINGS.put("entity.zoglin.ambient", "entity/zoglin/ambient.ogg");
        SOUND_MAPPINGS.put("entity.zoglin.angry", "entity/zoglin/angry.ogg");
        SOUND_MAPPINGS.put("entity.zoglin.attack", "entity/zoglin/attack.ogg");
        SOUND_MAPPINGS.put("entity.zoglin.death", "entity/zoglin/death.ogg");
        SOUND_MAPPINGS.put("entity.zoglin.hurt", "entity/zoglin/hurt.ogg");
        SOUND_MAPPINGS.put("entity.zoglin.step", "entity/zoglin/step.ogg");
        
        SOUND_MAPPINGS.put("entity.zombie.ambient", "entity/zombie/ambient.ogg");
        SOUND_MAPPINGS.put("entity.zombie.attack_wooden_door", "entity/zombie/attack_wooden_door.ogg");
        SOUND_MAPPINGS.put("entity.zombie.attack_iron_door", "entity/zombie/attack_iron_door.ogg");
        SOUND_MAPPINGS.put("entity.zombie.break_wooden_door", "entity/zombie/break_wooden_door.ogg");
        SOUND_MAPPINGS.put("entity.zombie.converted_to_drowned", "entity/zombie/converted_to_drowned.ogg");
        SOUND_MAPPINGS.put("entity.zombie.death", "entity/zombie/death.ogg");
        SOUND_MAPPINGS.put("entity.zombie.destroy_egg", "entity/zombie/destroy_egg.ogg");
        SOUND_MAPPINGS.put("entity.zombie.hurt", "entity/zombie/hurt.ogg");
        SOUND_MAPPINGS.put("entity.zombie.infect", "entity/zombie/infect.ogg");
        SOUND_MAPPINGS.put("entity.zombie.step", "entity/zombie/step.ogg");
        
        SOUND_MAPPINGS.put("entity.zombie_horse.ambient", "entity/zombie_horse/ambient.ogg");
        SOUND_MAPPINGS.put("entity.zombie_horse.angry", "entity/zombie_horse/angry.ogg");
        SOUND_MAPPINGS.put("entity.zombie_horse.death", "entity/zombie_horse/death.ogg");
        SOUND_MAPPINGS.put("entity.zombie_horse.eat", "entity/zombie_horse/eat.ogg");
        SOUND_MAPPINGS.put("entity.zombie_horse.hurt", "entity/zombie_horse/hurt.ogg");
        
        SOUND_MAPPINGS.put("entity.zombie_nautilus.ambient", "entity/zombie_nautilus/ambient.ogg");
        SOUND_MAPPINGS.put("entity.zombie_nautilus.ambient_land", "entity/zombie_nautilus/ambient_land.ogg");
        SOUND_MAPPINGS.put("entity.zombie_nautilus.dash", "entity/zombie_nautilus/dash.ogg");
        SOUND_MAPPINGS.put("entity.zombie_nautilus.dash_land", "entity/zombie_nautilus/dash_land.ogg");
        SOUND_MAPPINGS.put("entity.zombie_nautilus.dash_ready", "entity/zombie_nautilus/dash_ready.ogg");
        SOUND_MAPPINGS.put("entity.zombie_nautilus.dash_ready_land", "entity/zombie_nautilus/dash_ready_land.ogg");
        SOUND_MAPPINGS.put("entity.zombie_nautilus.death", "entity/zombie_nautilus/death.ogg");
        SOUND_MAPPINGS.put("entity.zombie_nautilus.death_land", "entity/zombie_nautilus/death_land.ogg");
        SOUND_MAPPINGS.put("entity.zombie_nautilus.eat", "entity/zombie_nautilus/eat.ogg");
        SOUND_MAPPINGS.put("entity.zombie_nautilus.hurt", "entity/zombie_nautilus/hurt.ogg");
        SOUND_MAPPINGS.put("entity.zombie_nautilus.hurt_land", "entity/zombie_nautilus/hurt_land.ogg");
        SOUND_MAPPINGS.put("entity.zombie_nautilus.swim", "entity/zombie_nautilus/swim.ogg");
        
        SOUND_MAPPINGS.put("entity.zombified_piglin.ambient", "entity/zombified_piglin/ambient.ogg");
        SOUND_MAPPINGS.put("entity.zombified_piglin.angry", "entity/zombified_piglin/angry.ogg");
        SOUND_MAPPINGS.put("entity.zombified_piglin.death", "entity/zombified_piglin/death.ogg");
        SOUND_MAPPINGS.put("entity.zombified_piglin.hurt", "entity/zombified_piglin/hurt.ogg");
        
        SOUND_MAPPINGS.put("entity.zombie_villager.ambient", "entity/zombie_villager/ambient.ogg");
        SOUND_MAPPINGS.put("entity.zombie_villager.converted", "entity/zombie_villager/converted.ogg");
        SOUND_MAPPINGS.put("entity.zombie_villager.cure", "entity/zombie_villager/cure.ogg");
        SOUND_MAPPINGS.put("entity.zombie_villager.death", "entity/zombie_villager/death.ogg");
        SOUND_MAPPINGS.put("entity.zombie_villager.hurt", "entity/zombie_villager/hurt.ogg");
        SOUND_MAPPINGS.put("entity.zombie_villager.step", "entity/zombie_villager/step.ogg");
        
        // Blocks
        SOUND_MAPPINGS.put("block.wooden_door.close", "block/wooden_door/close.ogg");
        SOUND_MAPPINGS.put("block.wooden_door.open", "block/wooden_door/open.ogg");
        SOUND_MAPPINGS.put("block.wooden_trapdoor.close", "block/wooden_trapdoor/close.ogg");
        SOUND_MAPPINGS.put("block.wooden_trapdoor.open", "block/wooden_trapdoor/open.ogg");
        SOUND_MAPPINGS.put("block.wooden_button.click_off", "block/wooden_button/click_off.ogg");
        SOUND_MAPPINGS.put("block.wooden_button.click_on", "block/wooden_button/click_on.ogg");
        SOUND_MAPPINGS.put("block.wooden_pressure_plate.click_off", "block/wooden_pressure_plate/click_off.ogg");
        SOUND_MAPPINGS.put("block.wooden_pressure_plate.click_on", "block/wooden_pressure_plate/click_on.ogg");
        SOUND_MAPPINGS.put("block.wood.break", "block/wood/break.ogg");
        SOUND_MAPPINGS.put("block.wood.fall", "block/wood/fall.ogg");
        SOUND_MAPPINGS.put("block.wood.hit", "block/wood/hit.ogg");
        SOUND_MAPPINGS.put("block.wood.place", "block/wood/place.ogg");
        SOUND_MAPPINGS.put("block.wood.step", "block/wood/step.ogg");
        SOUND_MAPPINGS.put("block.wool.break", "block/wool/break.ogg");
        SOUND_MAPPINGS.put("block.wool.fall", "block/wool/fall.ogg");
        SOUND_MAPPINGS.put("block.wool.hit", "block/wool/hit.ogg");
        SOUND_MAPPINGS.put("block.wool.place", "block/wool/place.ogg");
        SOUND_MAPPINGS.put("block.wool.step", "block/wool/step.ogg");
        
        // Wither
        SOUND_MAPPINGS.put("entity.wither.hurt", "entity/wither/hurt.ogg");
        SOUND_MAPPINGS.put("entity.wither.shoot", "entity/wither/shoot.ogg");
        SOUND_MAPPINGS.put("entity.wither.spawn", "entity/wither/spawn.ogg");
        
        SOUND_MAPPINGS.put("entity.wither_skeleton.ambient", "entity/wither_skeleton/ambient.ogg");
        SOUND_MAPPINGS.put("entity.wither_skeleton.death", "entity/wither_skeleton/death.ogg");
        SOUND_MAPPINGS.put("entity.wither_skeleton.hurt", "entity/wither_skeleton/hurt.ogg");
        SOUND_MAPPINGS.put("entity.wither_skeleton.step", "entity/wither_skeleton/step.ogg");
    }

    public static CompletableFuture<Void> ensureResourcePackInstalledAsync(Path minecraftDir) {
        return CompletableFuture.runAsync(() -> {
            try {
                ensureResourcePackInstalled(minecraftDir);
            } catch (Exception e) {
                NeoKitLogger.error("Failed to install resource pack", e);
            }
        });
    }

    public static void ensureResourcePackInstalled(Path minecraftDir) {
        try {
            Path resourcePacksDir = minecraftDir.resolve("resourcepacks");
            Path packFile = resourcePacksDir.resolve(PACK_FILE);

            if (isPackValid(packFile)) {
                enablePack(minecraftDir);
                return;
            }

            NeoKitLogger.info("Building missing sounds resource pack...");
            FileUtils.createDirectoryIfNotExists(resourcePacksDir);

            Path tempDir = Files.createTempDirectory("neokit-pack-");
            try {
                buildPack(tempDir);
                createZip(tempDir, packFile);
                NeoKitLogger.info("Resource pack created: " + packFile);
            } finally {
                deleteRecursive(tempDir);
            }

            enablePack(minecraftDir);
            NeoKitLogger.info("Resource pack installed and enabled");
        } catch (Exception e) {
            NeoKitLogger.error("Failed to install resource pack", e);
        }
    }

    private static boolean isPackValid(Path packFile) {
        if (!Files.exists(packFile)) return false;
        try {
            if (Files.size(packFile) == 0) return false;
        } catch (IOException e) { return false; }
        try (ZipFile zip = new ZipFile(packFile.toFile())) {
            return zip.getEntry("pack.mcmeta") != null
                && zip.getEntry("assets/minecraft/sounds.json") != null;
        } catch (Exception e) { return false; }
    }

    private static void buildPack(Path packDir) throws IOException {
        Path assetsDir = packDir.resolve("assets").resolve("minecraft");
        Path soundsDir = assetsDir.resolve("sounds");
        FileUtils.createDirectoryIfNotExists(soundsDir);

        // pack.mcmeta - use pack_format 46 for 1.21+
        Files.writeString(packDir.resolve("pack.mcmeta"), """
                {
                  "pack": {
                    "pack_format": 46,
                    "description": "NeoKit Launcher - Missing sounds fix"
                  }
                }
                """);

        // sounds.json
        StringBuilder sj = new StringBuilder("{\n");
        List<String> entries = new ArrayList<>(SOUND_MAPPINGS.keySet());
        for (int i = 0; i < entries.size(); i++) {
            String event = entries.get(i).replace("/", ".");
            String file = entries.get(i);
            sj.append("  \"").append(event).append("\": {\"sounds\": [{\"sound\": \"").append(file).append("\"}]}");
            if (i < entries.size() - 1) sj.append(",");
            sj.append("\n");
        }
        sj.append("}");
        Files.writeString(soundsDir.resolve("sounds.json"), sj.toString());

        // Create silent OGG files for each sound
        for (Map.Entry<String, String> entry : SOUND_MAPPINGS.entrySet()) {
            Path oggFile = soundsDir.resolve(entry.getValue() + ".ogg");
            FileUtils.createDirectoryIfNotExists(oggFile.getParent());
            byte[] silentOgg = createSilentOgg();
            Files.write(oggFile, silentOgg);
        }
    }

    private static byte[] createSilentOgg() {
        // Minimal valid OGG file (Opus, 1 channel, 48kHz, 1 sample = ~0.02ms silence)
        return new byte[]{
            // OggS header
            (byte)'O', (byte)'g', (byte)'g', (byte)'S', 0x00, 0x02, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
            0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00,
            // OpusHead packet
            0x01, (byte)'O', (byte)'p', (byte)'u', (byte)'s', (byte)'H', (byte)'e', (byte)'a', (byte)'d', 0x01, 0x01, 0x00, (byte)0x80, (byte)0xBB, 0x00, 0x00,
            0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
            // OggS header for OpusTags
            (byte)'O', (byte)'g', (byte)'g', (byte)'S', 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
            0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x02, 0x00, 0x00, 0x00,
            // OpusTags packet
            0x03, (byte)'O', (byte)'p', (byte)'u', (byte)'s', (byte)'T', (byte)'a', (byte)'g', (byte)'s', 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
            0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
            // OggS header for audio
            (byte)'O', (byte)'g', (byte)'g', (byte)'S', 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
            0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x04, 0x00, 0x00, 0x00,
            // Audio packet (1 frame of silence)
            0x00, (byte)0xFC, (byte)0xFF, (byte)0xFE
        };
    }

    private static void createZip(Path sourceDir, Path zipFile) throws IOException {
        try (FileOutputStream fos = new FileOutputStream(zipFile.toFile());
             ZipOutputStream zos = new ZipOutputStream(new BufferedOutputStream(fos))) {
            zos.setLevel(Deflater.DEFAULT_COMPRESSION);
            Files.walk(sourceDir).filter(p -> !Files.isDirectory(p)).forEach(p -> {
                try {
                    String entryName = sourceDir.relativize(p).toString().replace('\\', '/');
                    zos.putNextEntry(new ZipEntry(entryName));
                    Files.copy(p, zos);
                    zos.closeEntry();
                } catch (IOException e) { throw new UncheckedIOException(e); }
            });
        }
    }

    private static void enablePack(Path minecraftDir) {
        try {
            Path opts = minecraftDir.resolve("options.txt");
            if (!Files.exists(opts)) {
                NeoKitLogger.warning("options.txt not found, skipping pack enable");
                return;
            }
            String content = Files.readString(opts);
            if (content.contains(PACK_FILE)) return;
            String newContent = addResourcePackToOptions(content, PACK_FILE);
            if (!newContent.equals(content)) {
                Files.writeString(opts, newContent);
                NeoKitLogger.info("Resource pack enabled in options.txt");
            }
        } catch (Exception e) {
            NeoKitLogger.warning("Could not enable resource pack: " + e.getMessage());
        }
    }

    private static String addResourcePackToOptions(String content, String packName) {
        String prefix = "resourcePacks:[";
        int idx = content.indexOf(prefix);
        if (idx >= 0) {
            int end = content.indexOf(']', idx);
            if (end > idx) {
                String before = content.substring(0, idx + prefix.length());
                String after = content.substring(end);
                String middle = content.substring(idx + prefix.length(), end).trim();
                if (middle.isEmpty() || middle.equals("[]")) return before + packName + after;
                if (!middle.contains(packName)) return before + packName + "," + middle + after;
            }
        }
        return content + "\nresourcePacks:[" + packName + "]";
    }

    private static void deleteRecursive(Path path) {
        try {
            if (Files.exists(path))
                Files.walk(path).sorted(Comparator.reverseOrder()).forEach(p -> { try { Files.delete(p); } catch (IOException ignored) {} });
        } catch (IOException ignored) {}
    }
}
