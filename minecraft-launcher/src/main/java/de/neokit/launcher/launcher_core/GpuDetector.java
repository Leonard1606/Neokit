package de.neokit.launcher.launcher_core;

import de.neokit.launcher.utils.NeoKitLogger;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class GpuDetector {

    private static final Pattern LINUX_MEM_TOTAL = Pattern.compile("^MemTotal:\\s+(\\d+)\\s+kB$");
    private static final Pattern LSPCI_FIELD = Pattern.compile("\"([^\"]*)\"");
    private static long cachedSystemRamMb = 0;
    private static volatile CompletableFuture<SystemInfo> systemInfoFuture;

    public static class GpuInfo {
        public String name;
        public String driverVersion;
        public long vramMb;
        public String vendor;
        public String pnpClass;

        public GpuInfo(String name, String driverVersion, long vramMb, String vendor) {
            this.name = name;
            this.driverVersion = driverVersion;
            this.vramMb = vramMb;
            this.vendor = vendor;
        }

        public String getDisplayName() {
            return name != null ? name : "Unknown GPU";
        }

        public String getVramDisplay() {
            if (vramMb > 0) {
                if (vramMb >= 1024) {
                    return String.format("%.1f GB", vramMb / 1024.0);
                }
                return vramMb + " MB";
            }
            return "Unknown";
        }
    }

    public static class SystemInfo {
        public String osName;
        public String osVersion;
        public String cpuName;
        public int cpuCores;
        public int cpuThreads;
        public long totalRamMb;
        public List<GpuInfo> gpus;

        public SystemInfo() {
            this.gpus = new ArrayList<>();
        }
    }

    public static SystemInfo detectSystemInfo() {
        SystemInfo info = new SystemInfo();
        info.osName = System.getProperty("os.name");
        info.osVersion = System.getProperty("os.version") + " (" + System.getProperty("os.arch") + ")";

        String os = info.osName.toLowerCase(Locale.ROOT);
        if (os.startsWith("windows")) {
            detectWindows(info);
        } else if (os.contains("linux")) {
            detectLinux(info);
        }

        if (info.totalRamMb > 0) {
            cachedSystemRamMb = info.totalRamMb;
        }

        if (info.gpus.isEmpty()) {
            info.gpus.add(new GpuInfo("Unknown GPU", "Unknown", 0, "Unknown"));
        }

        return info;
    }

    public static CompletableFuture<SystemInfo> detectSystemInfoAsync() {
        CompletableFuture<SystemInfo> current = systemInfoFuture;
        if (current == null) {
            synchronized (GpuDetector.class) {
                current = systemInfoFuture;
                if (current == null) {
                    current = CompletableFuture.supplyAsync(GpuDetector::detectSystemInfo);
                    systemInfoFuture = current;
                }
            }
        }
        return current;
    }

    public static List<GpuInfo> detectGpus() {
        return detectSystemInfo().gpus;
    }

    public static GpuInfo detectPrimaryGpu() {
        List<GpuInfo> gpus = detectGpus();
        return gpus.isEmpty() ? new GpuInfo("Unknown GPU", "Unknown", 0, "Unknown") : gpus.get(0);
    }

    private static void detectWindows(SystemInfo info) {
        // CPU info via PowerShell
        try {
            String psScript =
                    "$cpu = Get-CimInstance -ClassName Win32_Processor | Select-Object -First 1\n" +
                    "Write-Output ('CPU_NAME=' + $cpu.Name.Trim())\n" +
                    "Write-Output ('CPU_CORES=' + $cpu.NumberOfCores.ToString())\n" +
                    "Write-Output ('CPU_THREADS=' + $cpu.NumberOfLogicalProcessors.ToString())\n";
            byte[] encoded = java.util.Base64.getEncoder().encode(psScript.getBytes(java.nio.charset.StandardCharsets.UTF_16LE));
            ProcessBuilder pb = new ProcessBuilder("powershell", "-NoProfile", "-EncodedCommand", new String(encoded));
            pb.redirectErrorStream(true);
            Process proc = pb.start();

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(proc.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    if (line.startsWith("CPU_NAME=")) {
                        info.cpuName = line.substring(9).trim();
                    } else if (line.startsWith("CPU_CORES=")) {
                        try { info.cpuCores = Integer.parseInt(line.substring(10).trim()); } catch (NumberFormatException ignored) {}
                    } else if (line.startsWith("CPU_THREADS=")) {
                        try { info.cpuThreads = Integer.parseInt(line.substring(12).trim()); } catch (NumberFormatException ignored) {}
                    }
                }
            }
        } catch (Exception e) {
            NeoKitLogger.debug("Failed to detect CPU via PowerShell: " + e.getMessage());
        }

        // System RAM via PowerShell
        try {
            String psScript =
                    "$cs = Get-CimInstance -ClassName Win32_ComputerSystem\n" +
                    "Write-Output ('RAM=' + $cs.TotalPhysicalMemory.ToString())\n";
            byte[] encoded = java.util.Base64.getEncoder().encode(psScript.getBytes(java.nio.charset.StandardCharsets.UTF_16LE));
            ProcessBuilder pb = new ProcessBuilder("powershell", "-NoProfile", "-EncodedCommand", new String(encoded));
            pb.redirectErrorStream(true);
            Process proc = pb.start();

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(proc.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    if (line.startsWith("RAM=")) {
                        try {
                            long bytes = Long.parseLong(line.substring(4).trim());
                            info.totalRamMb = bytes / (1024 * 1024);
                        } catch (NumberFormatException ignored) {}
                    }
                }
            }
        } catch (Exception e) {
            NeoKitLogger.debug("Failed to detect RAM via PowerShell: " + e.getMessage());
        }

        // GPU detection - try multiple methods
        info.gpus.addAll(detectWindowsGpuPowershell());
        if (info.gpus.isEmpty()) {
            info.gpus.addAll(detectWindowsGpuWmic());
        }
        if (info.gpus.isEmpty()) {
            info.gpus.addAll(detectWindowsGpuDxdiag());
        }

        detectNvidiaVram(info.gpus);
        info.gpus.sort(Comparator.comparingInt(GpuDetector::dedicatedScore).reversed());
    }

    private static void detectLinux(SystemInfo info) {
        try {
            Path cpuInfo = Path.of("/proc/cpuinfo");
            if (java.nio.file.Files.isReadable(cpuInfo)) {
                parseLinuxCpuInfo(info, java.nio.file.Files.readString(cpuInfo));
            }
        } catch (Exception e) {
            NeoKitLogger.debug("Failed to detect Linux CPU information: " + e.getMessage());
        }

        try {
            Path memoryInfo = Path.of("/proc/meminfo");
            if (java.nio.file.Files.isReadable(memoryInfo)) {
                info.totalRamMb = parseLinuxMemTotalMb(java.nio.file.Files.readString(memoryInfo));
            }
        } catch (Exception e) {
            NeoKitLogger.debug("Failed to detect Linux memory: " + e.getMessage());
        }

        info.gpus.addAll(detectLinuxNvidiaGpus());
        List<GpuInfo> pciGpus = detectLinuxPciGpus();
        boolean hasNvidiaFromSmi = info.gpus.stream().anyMatch(gpu -> isNvidiaGpu(gpu.name));
        for (GpuInfo gpu : pciGpus) {
            if (!hasNvidiaFromSmi || !isNvidiaGpu(gpu.name)) {
                info.gpus.add(gpu);
            }
        }
        info.gpus.sort(Comparator.comparingInt(GpuDetector::dedicatedScore).reversed());
    }

    static void parseLinuxCpuInfo(SystemInfo info, String cpuInfo) {
        Set<String> physicalCores = new HashSet<>();
        Map<String, String> cpu = new HashMap<>();
        int logicalProcessors = 0;

        for (String line : cpuInfo.split("\\R")) {
            if (line.isBlank()) {
                addLinuxCore(cpu, physicalCores);
                cpu.clear();
                continue;
            }
            int separator = line.indexOf(':');
            if (separator < 0) {
                continue;
            }
            String key = line.substring(0, separator).trim();
            String value = line.substring(separator + 1).trim();
            if ("processor".equals(key)) {
                logicalProcessors++;
            } else if ("model name".equals(key) && info.cpuName == null) {
                info.cpuName = value;
            } else if ("physical id".equals(key) || "core id".equals(key)) {
                cpu.put(key, value);
            }
        }
        addLinuxCore(cpu, physicalCores);

        info.cpuThreads = logicalProcessors > 0 ? logicalProcessors : Runtime.getRuntime().availableProcessors();
        info.cpuCores = physicalCores.isEmpty() ? info.cpuThreads : physicalCores.size();
    }

    private static void addLinuxCore(Map<String, String> cpu, Set<String> physicalCores) {
        String coreId = cpu.get("core id");
        if (coreId != null) {
            physicalCores.add(cpu.getOrDefault("physical id", "0") + ":" + coreId);
        }
    }

    static long parseLinuxMemTotalMb(String memoryInfo) {
        for (String line : memoryInfo.split("\\R")) {
            Matcher matcher = LINUX_MEM_TOTAL.matcher(line.trim());
            if (matcher.matches()) {
                try {
                    return Long.parseLong(matcher.group(1)) / 1024;
                } catch (NumberFormatException e) {
                    return 0;
                }
            }
        }
        return 0;
    }

    private static List<GpuInfo> detectLinuxNvidiaGpus() {
        Path executable = findNvidiaSmi();
        if (executable == null) {
            return List.of();
        }
        try {
            Process process = new ProcessBuilder(executable.toString(),
                    "--query-gpu=name,memory.total,driver_version", "--format=csv,noheader,nounits")
                    .redirectErrorStream(true)
                    .start();
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (process.waitFor() == 0) {
                return parseNvidiaSmiGpus(output);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            NeoKitLogger.debug("Linux NVIDIA GPU detection was interrupted");
        } catch (Exception e) {
            NeoKitLogger.debug("Linux NVIDIA GPU detection failed: " + e.getMessage());
        }
        return List.of();
    }

    static List<GpuInfo> parseNvidiaSmiGpus(String output) {
        List<GpuInfo> gpus = new ArrayList<>();
        for (String line : output.split("\\R")) {
            String[] fields = line.split(",", 3);
            if (fields.length < 2) {
                continue;
            }
            try {
                long memoryMb = Long.parseLong(fields[1].trim());
                if (memoryMb > 0) {
                    String driver = fields.length == 3 ? fields[2].trim() : "Unknown";
                    gpus.add(new GpuInfo(fields[0].trim(), driver, memoryMb, "NVIDIA"));
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return gpus;
    }

    private static List<GpuInfo> detectLinuxPciGpus() {
        try {
            Process process = new ProcessBuilder("lspci", "-mm", "-nn")
                    .redirectErrorStream(true)
                    .start();
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (process.waitFor() != 0) {
                return List.of();
            }
            return parseLinuxPciGpus(output);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            NeoKitLogger.debug("Linux PCI GPU detection was interrupted");
        } catch (Exception e) {
            NeoKitLogger.debug("Linux PCI GPU detection failed: " + e.getMessage());
        }
        return List.of();
    }

    static List<GpuInfo> parseLinuxPciGpus(String output) {
        List<GpuInfo> gpus = new ArrayList<>();
        for (String line : output.split("\\R")) {
            String lower = line.toLowerCase(Locale.ROOT);
            if (!(lower.contains("vga compatible controller") || lower.contains("3d controller")
                    || lower.contains("display controller"))) {
                continue;
            }
            Matcher matcher = LSPCI_FIELD.matcher(line);
            List<String> fields = new ArrayList<>();
            while (matcher.find()) {
                fields.add(matcher.group(1));
            }
            if (fields.size() < 3) {
                continue;
            }
            String vendor = fields.get(1).replaceAll("\\s+\\[[0-9a-fA-F]{4}\\]$", "").trim();
            String model = fields.get(2).replaceAll("\\s+\\[[0-9a-fA-F]{4}\\]$", "").trim();
            String name = (vendor + " " + model).trim();
            gpus.add(new GpuInfo(name, "Unknown", 0, vendor));
        }
        return gpus;
    }

    private static void detectNvidiaVram(List<GpuInfo> gpus) {
        if (gpus.stream().noneMatch(gpu -> isNvidiaGpu(gpu.name))) {
            return;
        }

        Path executable = findNvidiaSmi();
        if (executable == null) {
            return;
        }

        try {
            Process process = new ProcessBuilder(executable.toString(),
                    "--query-gpu=name,memory.total", "--format=csv,noheader,nounits")
                    .redirectErrorStream(true)
                    .start();
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            int exitCode = process.waitFor();
            if (exitCode == 0) {
                applyNvidiaSmiOutput(gpus, output);
            } else {
                NeoKitLogger.debug("nvidia-smi GPU memory query failed with exit code " + exitCode);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            NeoKitLogger.debug("nvidia-smi GPU memory query was interrupted");
        } catch (Exception e) {
            NeoKitLogger.debug("Failed to query NVIDIA GPU memory: " + e.getMessage());
        }
    }

    private static Path findNvidiaSmi() {
        boolean windows = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows");
        String executable = windows ? "nvidia-smi.exe" : "nvidia-smi";
        String path = System.getenv("PATH");
        if (path != null) {
            for (String directory : path.split(java.util.regex.Pattern.quote(File.pathSeparator))) {
                Path candidate = Path.of(directory, executable);
                if (windows ? candidate.toFile().isFile() : java.nio.file.Files.isExecutable(candidate)) {
                    return candidate;
                }
            }
        }

        String programFiles = System.getenv("ProgramFiles");
        if (windows && programFiles != null) {
            Path candidate = Path.of(programFiles, "NVIDIA Corporation", "NVSMI", "nvidia-smi.exe");
            if (candidate.toFile().isFile()) {
                return candidate;
            }
        }
        return null;
    }

    static void applyNvidiaSmiOutput(List<GpuInfo> gpus, String output) {
        Set<GpuInfo> matched = new HashSet<>();
        for (String line : output.split("\\R")) {
            int separator = line.lastIndexOf(',');
            if (separator <= 0) {
                continue;
            }

            String reportedName = line.substring(0, separator).trim();
            long memoryMb;
            try {
                memoryMb = Long.parseLong(line.substring(separator + 1).trim());
            } catch (NumberFormatException e) {
                continue;
            }
            if (memoryMb <= 0) {
                continue;
            }

            String normalizedName = reportedName.toLowerCase(Locale.ROOT);
            GpuInfo match = gpus.stream()
                    .filter(gpu -> !matched.contains(gpu) && isNvidiaGpu(gpu.name))
                    .filter(gpu -> {
                        String name = gpu.name.toLowerCase(Locale.ROOT);
                        return name.equals(normalizedName) || name.contains(normalizedName)
                                || normalizedName.contains(name);
                    })
                    .findFirst()
                    .orElse(null);
            if (match != null) {
                match.vramMb = memoryMb;
                matched.add(match);
            }
        }
    }

    private static boolean isNvidiaGpu(String name) {
        return name != null && name.toLowerCase(Locale.ROOT).contains("nvidia");
    }

    private static List<GpuInfo> detectWindowsGpuPowershell() {
        List<GpuInfo> gpus = new ArrayList<>();
        try {
            String psScript =
                    "$gpus = Get-CimInstance -ClassName Win32_VideoController | Where-Object { $_.Name -ne $null }\n" +
                    "foreach ($g in $gpus) {\n" +
                    "  $n = if ($g.Name) { $g.Name.Trim() } else { 'Unknown' }\n" +
                    "  $d = if ($g.DriverVersion) { $g.DriverVersion.Trim() } else { 'Unknown' }\n" +
                    "  $ram = 0\n" +
                    "  if ($g.AdapterRAM -and $g.AdapterRAM -gt 0) { $ram = [math]::Round($g.AdapterRAM / 1024 / 1024, 0) }\n" +
                    "  $compat = if ($g.AdapterCompatibility) { $g.AdapterCompatibility.Trim() } else { '' }\n" +
                    "  $pnp = if ($g.PNPClass) { $g.PNPClass.Trim() } else { '' }\n" +
                    "  $videoProc = if ($g.VideoProcessor) { $g.VideoProcessor.Trim() } else { '' }\n" +
                    "  $v = $compat\n" +
                    "  if ($v -eq '') { $v = $videoProc }\n" +
                    "  if ($v -eq '') { $v = 'Unknown' }\n" +
                    "  Write-Output ('GPU_NAME=' + $n)\n" +
                    "  Write-Output ('GPU_DRIVER=' + $d)\n" +
                    "  Write-Output ('GPU_VRAM=' + $ram.ToString())\n" +
                    "  Write-Output ('GPU_VENDOR=' + $v)\n" +
                    "  Write-Output ('GPU_PNP=' + $pnp)\n" +
                    "  Write-Output 'GPU_END'\n" +
                    "}\n";
            byte[] encoded = java.util.Base64.getEncoder().encode(psScript.getBytes(java.nio.charset.StandardCharsets.UTF_16LE));
            ProcessBuilder pb = new ProcessBuilder("powershell", "-NoProfile", "-EncodedCommand", new String(encoded));
            pb.redirectErrorStream(true);
            Process proc = pb.start();

            String name = "", driver = "", vendor = "", pnpClass = "";
            long vram = 0;

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(proc.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    if (line.startsWith("GPU_NAME=")) {
                        if (!name.isEmpty()) {
                            gpus.add(new GpuInfo(name, driver, vram, vendor));
                        }
                        name = line.substring(9);
                        driver = "";
                        vram = 0;
                        vendor = "";
                        pnpClass = "";
                    } else if (line.startsWith("GPU_DRIVER=")) {
                        driver = line.substring(11);
                    } else if (line.startsWith("GPU_VRAM=")) {
                        try { vram = Long.parseLong(line.substring(9)); } catch (NumberFormatException ignored) {}
                    } else if (line.startsWith("GPU_VENDOR=")) {
                        vendor = line.substring(11);
                    } else if (line.startsWith("GPU_PNP=")) {
                        pnpClass = line.substring(8);
                    } else if (line.equals("GPU_END")) {
                        if (!name.isEmpty()) {
                            GpuInfo gpu = new GpuInfo(name, driver, vram, vendor);
                            gpu.pnpClass = pnpClass;
                            gpus.add(gpu);
                            name = "";
                        }
                    }
                }
            }
        } catch (Exception e) {
            NeoKitLogger.debug("PowerShell GPU detection failed: " + e.getMessage());
        }
        return gpus;
    }

    private static List<GpuInfo> detectWindowsGpuWmic() {
        List<GpuInfo> gpus = new ArrayList<>();
        try {
            ProcessBuilder pb = new ProcessBuilder("wmic", "path", "win32_videocontroller", "get",
                    "Name,DriverVersion,AdapterRAM,VideoProcessor", "/format:list");
            pb.redirectErrorStream(true);
            Process proc = pb.start();

            String name = "", driver = "", vendor = "";
            long vram = 0;

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(proc.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    if (line.startsWith("Name=") && line.length() > 5) {
                        if (!name.isEmpty()) {
                            gpus.add(new GpuInfo(name, driver, vram, vendor));
                        }
                        name = line.substring(5);
                        driver = "";
                        vram = 0;
                        vendor = "";
                    } else if (line.startsWith("DriverVersion=") && line.length() > 15) {
                        driver = line.substring(15);
                    } else if (line.startsWith("AdapterRAM=") && line.length() > 11) {
                        try {
                            vram = Long.parseLong(line.substring(11)) / (1024 * 1024);
                        } catch (NumberFormatException ignored) {}
                    } else if (line.startsWith("VideoProcessor=") && line.length() > 15) {
                        vendor = line.substring(15);
                    }
                }
            }

            if (!name.isEmpty()) {
                gpus.add(new GpuInfo(name, driver, vram, vendor));
            }
        } catch (Exception e) {
            NeoKitLogger.debug("wmic GPU detection failed: " + e.getMessage());
        }
        return gpus;
    }

    private static List<GpuInfo> detectWindowsGpuDxdiag() {
        List<GpuInfo> gpus = new ArrayList<>();
        try {
            ProcessBuilder pb = new ProcessBuilder("cmd", "/c", "dxdiag", "/t", "dxdiag_output.txt");
            pb.redirectErrorStream(true);
            Process proc = pb.start();
            proc.waitFor();

            java.nio.file.Path file = java.nio.file.Paths.get("dxdiag_output.txt");
            if (java.nio.file.Files.exists(file)) {
                String content = java.nio.file.Files.readString(file);
                String[] sections = content.split("\\[Display Devices\\]");
                if (sections.length > 1) {
                    String displaySection = sections[1].split("\\[")[0];
                    for (String line : displaySection.split("\n")) {
                        line = line.trim();
                        if (line.startsWith("Card name:")) {
                            String name = line.substring(10).trim();
                            if (!name.isEmpty()) {
                                gpus.add(new GpuInfo(name, "Unknown", 0, "Unknown"));
                            }
                        } else if (line.startsWith("Display Memory:")) {
                            String mem = line.substring(15).trim();
                            String num = mem.replaceAll("[^0-9]", "");
                            if (!num.isEmpty()) {
                                try {
                                    long vram = Long.parseLong(num);
                                    if (!gpus.isEmpty()) {
                                        gpus.get(0).vramMb = vram;
                                    }
                                } catch (NumberFormatException ignored) {}
                            }
                        }
                    }
                }
                java.nio.file.Files.deleteIfExists(file);
            }
        } catch (Exception e) {
            NeoKitLogger.debug("dxdiag GPU detection failed: " + e.getMessage());
        }
        return gpus;
    }

    private static int dedicatedScore(GpuInfo gpu) {
        String name = (gpu.name != null ? gpu.name : "").toLowerCase();
        String vendor = (gpu.vendor != null ? gpu.vendor : "").toLowerCase();
        String pnp = (gpu.pnpClass != null ? gpu.pnpClass : "").toLowerCase();
        String combined = name + " " + vendor + " " + pnp;
        if (combined.contains("nvidia") || combined.contains("geforce") || combined.contains("rtx") || combined.contains("gtx")) return 10;
        if (combined.contains("amd") || combined.contains("radeon")) return 9;
        if (combined.contains("intel")) return 0;
        if (gpu.vramMb >= 1024) return 5;
        return 0;
    }

    public static long getTotalSystemRamMb() {
        if (cachedSystemRamMb > 0) {
            return cachedSystemRamMb;
        }
        detectSystemInfo();
        return cachedSystemRamMb > 0 ? cachedSystemRamMb : Runtime.getRuntime().maxMemory() / (1024 * 1024);
    }

    public static int getRecommendedMaxRam() {
        return recommendedMaxRam(getTotalSystemRamMb());
    }

    static int recommendedMaxRam(long totalMb) {
        long totalGb = Math.round(totalMb / 1024.0);
        if (totalGb >= 32) return 12;
        if (totalGb >= 16) return 8;
        if (totalGb >= 8) return 4;
        if (totalGb >= 4) return 2;
        return 1;
    }
}
