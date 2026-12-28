package de.neokit.launcher.service;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.neokit.launcher.framework.ServiceRegistry;
import de.neokit.launcher.utils.DownloadUtils;
import de.neokit.launcher.utils.NeoKitLogger;
import de.neokit.launcher.version_manager.Version;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

public class AssetDownloader {

    public AssetDownloader() {
        ServiceRegistry.getInstance().register(AssetDownloader.class, this);
    }

    public void downloadAssets(Version version, Path mcDir) {
        Path versionDir = mcDir.resolve("versions").resolve(version.getId());
        Path versionJsonPath = versionDir.resolve(version.getId() + ".json");
        if (!Files.exists(versionJsonPath)) return;

        try {
            String json = Files.readString(versionJsonPath);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();

            if (!root.has("assetIndex")) return;
            JsonObject assetIndex = root.getAsJsonObject("assetIndex");
            if (!assetIndex.has("id") || !assetIndex.has("url")) return;

            String assetIndexId = assetIndex.get("id").getAsString();
            String assetIndexUrl = assetIndex.get("url").getAsString();

            Path assetsDir = mcDir.resolve("assets");
            Path indexesDir = assetsDir.resolve("indexes");
            Path objectsDir = assetsDir.resolve("objects");
            Path indexPath = indexesDir.resolve(assetIndexId + ".json");

            if (!Files.exists(indexPath)) {
                Files.createDirectories(indexesDir);
                NeoKitLogger.info("Downloading asset index: " + assetIndexId);
                String indexSha1 = assetIndex.has("sha1") ? assetIndex.get("sha1").getAsString() : null;
                DownloadUtils.downloadFile(assetIndexUrl, indexPath, null, indexSha1).join();
                NeoKitLogger.info("Downloaded asset index: " + assetIndexId);
            }

            String indexJson = Files.readString(indexPath);
            JsonObject indexRoot = JsonParser.parseString(indexJson).getAsJsonObject();
            if (!indexRoot.has("objects")) return;

            JsonObject objects = indexRoot.getAsJsonObject("objects");
            int downloaded = 0;
            int skipped = 0;

            for (Map.Entry<String, JsonElement> entry : objects.entrySet()) {
                String assetName = entry.getKey();
                JsonObject assetObj = entry.getValue().getAsJsonObject();
                String hash = assetObj.get("hash").getAsString();
                int size = assetObj.get("size").getAsInt();

                String hashPrefix = hash.substring(0, 2);
                Path assetPath = objectsDir.resolve(hashPrefix).resolve(hash);

                if (Files.exists(assetPath)) {
                    skipped++;
                    continue;
                }

                String downloadUrl = "https://resources.download.minecraft.net/" + hashPrefix + "/" + hash;
                try {
                    Files.createDirectories(assetPath.getParent());
                    DownloadUtils.downloadFile(downloadUrl, assetPath, null, hash).join();
                    downloaded++;
                } catch (Exception e) {
                    NeoKitLogger.warning("Failed to download asset: " + assetName + " - " + e.getMessage());
                }
            }

            NeoKitLogger.info("Assets: " + downloaded + " downloaded, " + skipped + " cached");

        } catch (Exception e) {
            NeoKitLogger.warning("Failed to download assets: " + e.getMessage());
        }
    }
}
