package de.neokit.launcher.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.neokit.launcher.framework.ServiceRegistry;
import de.neokit.launcher.utils.NeoKitLogger;
import de.neokit.launcher.version_manager.Version;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

public class NativeExtractor {

    private final LibraryResolver libraryResolver;

    public NativeExtractor() {
        this.libraryResolver = ServiceRegistry.getInstance().get(LibraryResolver.class);
        ServiceRegistry.getInstance().register(NativeExtractor.class, this);
    }

    public void extractNatives(Version version, Path mcDir, Path nativesDir) throws IOException {
        Files.createDirectories(nativesDir);

        Path librariesDir = mcDir.resolve("libraries");
        List<String> natives = getNativesFromVersion(version, librariesDir);

        for (String nativePath : natives) {
            Path libPath = librariesDir.resolve(nativePath);
            if (Files.exists(libPath)) {
                try (var zip = new java.util.zip.ZipFile(libPath.toFile())) {
                    zip.stream()
                        .filter(e -> e.getName().endsWith(".dll") || e.getName().endsWith(".so") || e.getName().endsWith(".dylib"))
                        .forEach(e -> {
                            try {
                                Path target = nativesDir.resolve(Paths.get(e.getName()).getFileName());
                                Files.copy(zip.getInputStream(e), target, StandardCopyOption.REPLACE_EXISTING);
                            } catch (IOException ex) {
                                NeoKitLogger.warning("Failed to extract native: " + e.getName());
                            }
                        });
                }
            }
        }
    }

    private List<String> getNativesFromVersion(Version version, Path librariesDir) {
        List<String> natives = new ArrayList<>();
        Path versionDir = librariesDir.getParent().resolve("versions").resolve(version.getId());
        Path versionJsonPath = versionDir.resolve(version.getId() + ".json");

        if (!Files.exists(versionJsonPath)) return natives;

        try {
            String json = Files.readString(versionJsonPath);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            JsonArray libraries = root.getAsJsonArray("libraries");
            if (libraries != null) {
                for (JsonElement lib : libraries) {
                    JsonObject libObj = lib.getAsJsonObject();
                    if (libObj.has("rules") && !libraryResolver.evaluateRules(libObj.getAsJsonArray("rules"))) {
                        continue;
                    }
                    if (libObj.has("natives")) {
                        JsonObject nativesObj = libObj.getAsJsonObject("natives");
                        String os = System.getProperty("os.name").toLowerCase();
                        String osKey = os.contains("win") ? "windows" :
                                          os.contains("mac") ? "osx" : "linux";
                        JsonElement classifierElem = nativesObj.get(osKey);
                        if (classifierElem == null) continue;
                        String classifier = classifierElem.getAsString();
                        String name = libObj.get("name").getAsString();
                        String[] parts = name.split(":");
                        if (parts.length >= 3) {
                            String path = parts[0].replace('.', '/') + '/' + parts[1] + '/' + parts[2] + '/' +
                                          parts[1] + '-' + parts[2] + '-' + classifier + ".jar";
                            natives.add(path);
                        }
                    }
                }
            }
        } catch (Exception e) {
            NeoKitLogger.warning("Failed to parse natives from version.json: " + e.getMessage());
        }
        return natives;
    }
}
