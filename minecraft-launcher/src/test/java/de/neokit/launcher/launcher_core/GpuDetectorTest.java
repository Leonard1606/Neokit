package de.neokit.launcher.launcher_core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GpuDetectorTest {

    @Test
    void nvidiaSmiReplacesTruncatedWmiVideoMemory() {
        GpuDetector.GpuInfo nvidia = new GpuDetector.GpuInfo(
                "NVIDIA GeForce RTX 3080", "driver", 4095, "NVIDIA");
        GpuDetector.GpuInfo virtual = new GpuDetector.GpuInfo(
                "Parsec Virtual Display Adapter", "driver", 0, "Unknown");
        List<GpuDetector.GpuInfo> gpus = new ArrayList<>(List.of(nvidia, virtual));

        GpuDetector.applyNvidiaSmiOutput(gpus, "NVIDIA GeForce RTX 3080, 10240");

        assertEquals(10240, nvidia.vramMb);
        assertEquals(0, virtual.vramMb);
    }

    @Test
    void roundsNearWholeInstalledMemoryForRecommendationTier() {
        assertEquals(12, GpuDetector.recommendedMaxRam(32706));
    }

    @Test
    void parsesLinuxCpuCoresThreadsAndName() {
        GpuDetector.SystemInfo info = new GpuDetector.SystemInfo();
        String cpuInfo = """
                processor : 0
                model name : Example CPU
                physical id : 0
                core id : 0

                processor : 1
                model name : Example CPU
                physical id : 0
                core id : 1
                """;

        GpuDetector.parseLinuxCpuInfo(info, cpuInfo);

        assertEquals("Example CPU", info.cpuName);
        assertEquals(2, info.cpuCores);
        assertEquals(2, info.cpuThreads);
    }

    @Test
    void parsesLinuxMemoryAndNvidiaGpuDetails() {
        assertEquals(32000, GpuDetector.parseLinuxMemTotalMb("MemTotal:       32768000 kB\nMemFree: 1024 kB"));

        List<GpuDetector.GpuInfo> gpus = GpuDetector.parseNvidiaSmiGpus(
                "NVIDIA GeForce RTX 3080, 10240, 550.54");

        assertEquals(1, gpus.size());
        assertEquals("NVIDIA GeForce RTX 3080", gpus.get(0).name);
        assertEquals(10240, gpus.get(0).vramMb);
        assertEquals("550.54", gpus.get(0).driverVersion);
    }

    @Test
    void parsesLinuxPciGpuNames() {
        List<GpuDetector.GpuInfo> gpus = GpuDetector.parseLinuxPciGpus(
                "01:00.0 \"VGA compatible controller [0300]\" " +
                        "\"NVIDIA Corporation [10de]\" \"GA102 [GeForce RTX 3080] [2206]\"");

        assertEquals(1, gpus.size());
        assertTrue(gpus.get(0).name.contains("GeForce RTX 3080"));
    }
}
