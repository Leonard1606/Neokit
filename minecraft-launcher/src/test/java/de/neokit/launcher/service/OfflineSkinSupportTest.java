package de.neokit.launcher.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OfflineSkinSupportTest {
    @TempDir
    Path tempDirectory;

    @Test
    void doesNotPrepareOfflineSkinWhenDisabled() throws Exception {
        String versionId = "1.8.9-OptiFine";

        assertEquals(versionId, OfflineSkinSupport.prepareForLaunch(
                versionId, "offline", tempDirectory, false));
    }

    @Test
    void prefersForgeForLegacyVersionsThatDoNotSupportFabric() {
        assertEquals(List.of("forge", "fabric", "quilt"),
                OfflineSkinSupport.preferredLoaderOrder("1.8.9"));
    }

    @Test
    void prefersFabricForModernAndSnapshotVersions() {
        assertEquals(List.of("fabric", "quilt", "forge"),
                OfflineSkinSupport.preferredLoaderOrder("26.4.1"));
        assertEquals(List.of("fabric", "quilt", "forge"),
                OfflineSkinSupport.preferredLoaderOrder("24w10a"));
    }

    @Test
    void identifiesExistingNeoForgeProfileWithoutChangingIt() throws IOException {
        String versionId = "1.21.1-neoforge";
        Path versionDirectory = tempDirectory.resolve("versions").resolve(versionId);
        Files.createDirectories(versionDirectory);
        Files.writeString(versionDirectory.resolve(versionId + ".json"), """
                {
                  "id": "1.21.1-neoforge",
                  "inheritsFrom": "1.21.1",
                  "mainClass": "cpw.mods.modlauncher.Launcher",
                  "libraries": [{"name": "net.neoforged:neoforge:21.1.1"}]
                }
                """);

        OfflineSkinSupport.ExternalLoaderProfile profile =
                OfflineSkinSupport.readExternalLoaderProfile(versionId, tempDirectory);

        assertEquals("1.21.1", profile.minecraftVersion());
        assertEquals("neoforge", profile.loader());
    }
}
