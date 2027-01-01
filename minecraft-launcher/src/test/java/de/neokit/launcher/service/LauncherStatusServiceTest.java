package de.neokit.launcher.service;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LauncherStatusServiceTest {

    @Test
    void reportsUpdateWhenGithubCommitIsNewerThanBuild() {
        Instant buildTime = Instant.parse("2026-12-28T20:00:00Z");
        Instant latestCommitTime = Instant.parse("2026-12-28T21:00:00Z");

        assertTrue(LauncherStatusService.isUpdateAvailable(buildTime, latestCommitTime));
    }

    @Test
    void doesNotReportUpdateWhenBuildIncludesLatestCommit() {
        Instant buildTime = Instant.parse("2026-12-28T21:00:00Z");
        Instant latestCommitTime = Instant.parse("2026-12-28T21:00:00Z");

        assertFalse(LauncherStatusService.isUpdateAvailable(buildTime, latestCommitTime));
    }

    @Test
    void comparesPublishedReleaseVersionWithInstalledVersion() {
        assertTrue(LauncherStatusService.isNewerReleaseVersion("v1.0.1", "1.0.0"));
        assertFalse(LauncherStatusService.isNewerReleaseVersion("v1.0.0", "1.0.0"));
        assertFalse(LauncherStatusService.isNewerReleaseVersion("v1.0.0", "1.0.1"));
    }

    @Test
    void prefersAppImageOnArchLinux() {
        assertEquals(List.of(".appimage", ".jar"),
                LauncherStatusService.preferredExtensions("Linux", "arch"));
    }

    @Test
    void prefersNativePackageOnDebianAndFedora() {
        assertEquals(List.of(".deb", ".appimage", ".jar"),
                LauncherStatusService.preferredExtensions("Linux", "ubuntu debian"));
        assertEquals(List.of(".rpm", ".appimage", ".jar"),
                LauncherStatusService.preferredExtensions("Linux", "fedora"));
    }

    @Test
    void selectsLinuxAssetAndMatchingChecksum() {
        JsonObject release = JsonParser.parseString("""
                {
                  "assets": [
                    {"name": "NeoKit-1.0.0.deb", "browser_download_url": "https://example.org/neokit.deb"},
                    {"name": "NeoKit-1.0.0.deb.sha256", "browser_download_url": "https://example.org/neokit.deb.sha256"},
                    {"name": "NeoKit-1.0.0.AppImage", "browser_download_url": "https://example.org/neokit.AppImage"}
                  ]
                }
                """).getAsJsonObject();

        LauncherStatusService.ReleaseAsset appImage = LauncherStatusService.findReleaseAsset(
                release, "Linux", "arch");
        assertNotNull(appImage);
        assertEquals("NeoKit-1.0.0.AppImage", appImage.name());
        assertEquals("", appImage.sha256Url());

        LauncherStatusService.ReleaseAsset deb = LauncherStatusService.findReleaseAsset(
                release, "Linux", "debian");
        assertNotNull(deb);
        assertEquals("NeoKit-1.0.0.deb", deb.name());
        assertEquals("https://example.org/neokit.deb.sha256", deb.sha256Url());
    }
}
