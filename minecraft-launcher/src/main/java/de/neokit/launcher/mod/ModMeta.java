package de.neokit.launcher.mod;

import java.util.ArrayList;
import java.util.List;

public class ModMeta {

    public static final String LOADER_FORGE = "forge";
    public static final String LOADER_NEOFORGE = "neoforge";
    public static final String LOADER_FABRIC = "fabric";
    public static final String LOADER_QUILT = "quilt";
    public static final String LOADER_OPTIFINE = "optifine";
    public static final String LOADER_UNKNOWN = "unknown";

    private String modId = "";
    private String name = "";
    private String version = "";
    private final List<String> loaders = new ArrayList<>();
    private String minecraftVersionRange = "";
    private String description = "";
    private String clientSide = "";
    private String serverSide = "";
    private final List<String> requiredMods = new ArrayList<>();
    private final List<String> optionalMods = new ArrayList<>();
    private final List<String> incompatibleWith = new ArrayList<>();
    private boolean optifineInstaller = false;
    private boolean optifinePackaged = false;

    public String getModId() { return modId; }
    public void setModId(String modId) { this.modId = modId == null ? "" : modId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name == null ? "" : name; }

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version == null ? "" : version; }

    public List<String> getLoaders() { return loaders; }
    public void addLoader(String loader) {
        if (loader != null && !loaders.contains(loader)) {
            loaders.add(loader);
        }
    }
    public String getPrimaryLoader() {
        return loaders.isEmpty() ? LOADER_UNKNOWN : loaders.get(0);
    }
    public boolean supportsLoader(String loader) {
        if (loaders.isEmpty()) return true;
        if (loader == null) return false;
        if (loaders.contains(loader)) return true;
        if (LOADER_FORGE.equals(loader) && loaders.contains(LOADER_NEOFORGE)) return true;
        if (LOADER_NEOFORGE.equals(loader) && loaders.contains(LOADER_FORGE)) return true;
        return false;
    }
    public boolean isFabricFamily() {
        return loaders.contains(LOADER_FABRIC) || loaders.contains(LOADER_QUILT);
    }

    public String getMinecraftVersionRange() { return minecraftVersionRange; }
    public void setMinecraftVersionRange(String range) {
        this.minecraftVersionRange = range == null ? "" : range.trim();
    }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description == null ? "" : description; }

    public String getClientSide() { return clientSide; }
    public void setClientSide(String clientSide) {
        this.clientSide = normalizeSide(clientSide);
    }

    public String getServerSide() { return serverSide; }
    public void setServerSide(String serverSide) {
        this.serverSide = normalizeSide(serverSide);
    }

    private static String normalizeSide(String side) {
        if (side == null) return "";
        String normalized = side.trim().toLowerCase(java.util.Locale.ROOT);
        return switch (normalized) {
            case "required", "optional", "unsupported" -> normalized;
            default -> "";
        };
    }

    public List<String> getRequiredMods() { return requiredMods; }
    public List<String> getOptionalMods() { return optionalMods; }
    public List<String> getIncompatibleWith() { return incompatibleWith; }

    public boolean isOptifineInstaller() { return optifineInstaller; }
    public void setOptifineInstaller(boolean optifineInstaller) { this.optifineInstaller = optifineInstaller; }

    public boolean isOptifinePackaged() { return optifinePackaged; }
    public void setOptifinePackaged(boolean optifinePackaged) { this.optifinePackaged = optifinePackaged; }

    public boolean isOptifine() { return optifineInstaller || optifinePackaged || loaders.contains(LOADER_OPTIFINE); }

    public String displaySummary() {
        StringBuilder sb = new StringBuilder();
        if (!name.isEmpty()) sb.append(name);
        else if (!modId.isEmpty()) sb.append(modId);
        else sb.append("(unbekannte Mod)");
        if (!version.isEmpty()) sb.append(" v").append(version);
        if (!loaders.isEmpty()) sb.append(" [").append(String.join("+", loaders)).append("]");
        return sb.toString();
    }
}
