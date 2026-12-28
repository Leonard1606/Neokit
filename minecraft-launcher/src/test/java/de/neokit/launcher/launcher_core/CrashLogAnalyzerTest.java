package de.neokit.launcher.launcher_core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CrashLogAnalyzerTest {
    @TempDir
    Path minecraftDir;

    @Test
    void analyzesTheTailOfLargeLogsAndExtractsTheCause() throws IOException {
        Path logsDir = Files.createDirectories(minecraftDir.resolve("logs"));
        String logContent = "unrelated log line\n".repeat(5000)
                + "---- Minecraft Crash Report ----\n"
                + "Caused by: java.lang.IllegalStateException: invalid session\n";
        Files.writeString(logsDir.resolve("latest.log"), logContent);

        CrashLogAnalyzer.LaunchDiagnosis diagnosis = CrashLogAnalyzer.analyze(minecraftDir, "test-version");

        assertTrue(diagnosis.crashed);
        assertTrue(diagnosis.summary.contains("invalid session"));
    }

    @Test
    void doesNotReportCrashForLogsWithoutCrashMarkers() throws IOException {
        Path logsDir = Files.createDirectories(minecraftDir.resolve("logs"));
        Files.writeString(logsDir.resolve("latest.log"), "Minecraft closed normally.\n");

        CrashLogAnalyzer.LaunchDiagnosis diagnosis = CrashLogAnalyzer.analyze(minecraftDir, "test-version");

        assertFalse(diagnosis.crashed);
    }
}
