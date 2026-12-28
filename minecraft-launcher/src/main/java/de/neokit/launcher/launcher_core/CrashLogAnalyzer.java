package de.neokit.launcher.launcher_core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import de.neokit.launcher.utils.NeoKitLogger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Stage 8: Analyse von Crash-Logs nach fehlgeschlagenem Start.
 * Wertet logs/latest.log und den neuesten crash-reports-Eintrag aus und
 * schreibt einen Launch-Status ("ok"/"error") in versions/<id>/neokit-launch-status.json.
 */
public class CrashLogAnalyzer {

    private static final int LOG_TAIL_CHARS = 60_000;

    private static final Pattern[] CRASH_MARKERS = {
        Pattern.compile("---- Minecraft Crash Report ----"),
        Pattern.compile("-- DO NOT REPORT THIS TO BUGTRACKERS"),
        Pattern.compile("A fatal error has been detected by the Java Runtime"),
        Pattern.compile("ModLoadingException"),
        Pattern.compile("Missing or unsupported mandatory dependencies"),
        Pattern.compile("Hard dependency error"),
        Pattern.compile("Missing or unsupported mandatory mods?"),
        Pattern.compile("net\\.fabricmc\\.loader\\.impl\\.FormattedException"),
        Pattern.compile("org\\.quiltmc\\.loader\\.impl\\.loader\\.QuiltLoaderImpl"),
        Pattern.compile("java\\.lang\\.NoClassDefFoundError"),
        Pattern.compile("java\\.lang\\.NoSuchMethodError"),
        Pattern.compile("Exception in thread \\\"main\\\""),
        Pattern.compile("Caused by:")
    };

    private static final Pattern MOD_CONTEXT = Pattern.compile(
            "Mod [A-Za-z0-9_\\-.]+ (?:requires|conflicts with) [A-Za-z0-9_\\-.]+|[A-Za-z0-9_\\-]+ requires [A-Za-z0-9_\\-]+|[A-Za-z0-9_\\-]+ conflicts with [A-Za-z0-9_\\-]+");

    public static class LaunchDiagnosis {
        public boolean crashed;
        public String summary = "";
        public final List<String> issues = new ArrayList<>();
        public final List<String> likelyMods = new ArrayList<>();
    }

    private CrashLogAnalyzer() {}

    public static LaunchDiagnosis analyze(Path mcDir, String versionId) {
        LaunchDiagnosis diag = new LaunchDiagnosis();
        StringBuilder text = new StringBuilder();
        readLatestLog(mcDir, text);
        readNewestCrashReport(mcDir, text);

        if (text.length() == 0) return diag;
        String content = text.toString();

        for (Pattern p : CRASH_MARKERS) {
            Matcher m = p.matcher(content);
            if (m.find()) {
                diag.crashed = true;
                int start = Math.max(0, m.start() - 200);
                int end = Math.min(content.length(), m.start() + 300);
                diag.summary = p.pattern();
                diag.issues.add("Marker: " + p.pattern());
                diag.issues.add(sanitize(content.substring(start, end)).replace('\n', ' '));
                break;
            }
        }

        if (diag.crashed) {
            Matcher mods = MOD_CONTEXT.matcher(content);
            int guard = 0;
            while (mods.find() && guard < 20) {
                String hit = sanitize(mods.group()).trim();
                if (!hit.isEmpty() && !diag.likelyMods.contains(hit)) {
                    diag.likelyMods.add(hit);
                }
                guard++;
            }
        }

        NeoKitLogger.info("Crash-Analyse für " + versionId + ": crashed=" + diag.crashed
                + ", Mods=" + diag.likelyMods.size());
        return diag;
    }

    public static void writeStatus(Path versionDir, String status, String summary, int exitCode) {
        try {
            Files.createDirectories(versionDir);
            JsonObject obj = new JsonObject();
            obj.addProperty("status", status);
            obj.addProperty("exitCode", exitCode);
            obj.addProperty("summary", summary == null ? "" : summary);
            obj.addProperty("timestamp", System.currentTimeMillis());
            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            Files.writeString(versionDir.resolve("neokit-launch-status.json"), gson.toJson(obj),
                    StandardCharsets.UTF_8);
        } catch (IOException e) {
            NeoKitLogger.warning("Failed to write launch status for " + versionDir.getFileName() + ": " + e.getMessage());
        }
    }

    private static void readLatestLog(Path mcDir, StringBuilder text) {
        try {
            Path log = mcDir.resolve("logs").resolve("latest.log");
            if (!Files.exists(log)) return;
            byte[] bytes = Files.readAllBytes(log);
            int start = Math.max(0, bytes.length - LOG_TAIL_CHARS);
            text.append(new String(bytes, start, bytes.length - start, StandardCharsets.UTF_8));
            text.append('\n');
        } catch (Exception e) {
            NeoKitLogger.warning("Failed to read latest.log: " + e.getMessage());
        }
    }

    private static void readNewestCrashReport(Path mcDir, StringBuilder text) {
        try {
            Path crashDir = mcDir.resolve("crash-reports");
            if (!Files.isDirectory(crashDir)) return;
            try (var stream = Files.list(crashDir)) {
                var newest = stream.filter(p -> p.getFileName().toString().endsWith(".txt"))
                        .max(Comparator.comparingLong(p -> p.toFile().lastModified()));
                if (newest.isPresent()) {
                    byte[] bytes = Files.readAllBytes(newest.get());
                    text.append(new String(bytes, 0, Math.min(bytes.length, LOG_TAIL_CHARS), StandardCharsets.UTF_8));
                }
            }
        } catch (Exception e) {
            NeoKitLogger.warning("Failed to read crash reports: " + e.getMessage());
        }
    }

    private static String sanitize(String s) {
        return s == null ? "" : s.replaceAll("[\\r\\t]+", " ").replaceAll("[ \\n]{2,}", " ").trim();
    }
}
