package de.neokit.launcher.service;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertFalse;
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
}
