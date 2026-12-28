package de.neokit.launcher.loader;

public enum LoaderType {
    FABRIC("fabric", "Fabric"),
    QUILT("quilt", "Quilt"),
    FORGE("forge", "Forge");

    private final String id;
    private final String displayName;

    LoaderType(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static LoaderType fromId(String id) {
        if (id == null) return null;
        for (LoaderType t : values()) {
            if (t.id.equalsIgnoreCase(id)) return t;
        }
        return null;
    }
}
