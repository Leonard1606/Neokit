package de.neokit.launcher.version_manager;

import java.time.ZonedDateTime;

public class Version {
    private String id;
    private String type;
    private String url;
    private ZonedDateTime time;
    private ZonedDateTime releaseTime;
    private String sha1;
    private long size;
    private boolean synced;
    private String complianceLevel;
    private boolean custom;
    private String description;
    private String localJarPath;
    private String localJsonPath;

    public enum Type {
        RELEASE, SNAPSHOT, OLD_BETA, OLD_ALPHA, CUSTOM, UNKNOWN;

        public static Type fromString(String s) {
            if (s == null) return UNKNOWN;
            return switch (s.toLowerCase()) {
                case "release" -> RELEASE;
                case "snapshot" -> SNAPSHOT;
                case "old_beta" -> OLD_BETA;
                case "old_alpha" -> OLD_ALPHA;
                case "custom" -> CUSTOM;
                default -> UNKNOWN;
            };
        }
    }

    public Type getType() {
        return Type.fromString(type);
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getTypeRaw() {
        return type;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public ZonedDateTime getTime() { return time; }
    public void setTime(ZonedDateTime time) { this.time = time; }
    public ZonedDateTime getReleaseTime() { return releaseTime; }
    public void setReleaseTime(ZonedDateTime releaseTime) { this.releaseTime = releaseTime; }
    public String getSha1() { return sha1; }
    public void setSha1(String sha1) { this.sha1 = sha1; }
    public long getSize() { return size; }
    public void setSize(long size) { this.size = size; }
    public boolean isSynced() { return synced; }
    public void setSynced(boolean synced) { this.synced = synced; }
    public String getComplianceLevel() { return complianceLevel; }
    public void setComplianceLevel(String complianceLevel) { this.complianceLevel = complianceLevel; }
    public boolean isCustom() { return custom; }
    public void setCustom(boolean custom) { this.custom = custom; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getLocalJarPath() { return localJarPath; }
    public void setLocalJarPath(String localJarPath) { this.localJarPath = localJarPath; }
    public String getLocalJsonPath() { return localJsonPath; }
    public void setLocalJsonPath(String localJsonPath) { this.localJsonPath = localJsonPath; }

    public static Version createCustom(String id, String description, String type) {
        Version v = new Version();
        v.id = id;
        v.type = type != null ? type : "custom";
        v.custom = true;
        v.description = description;
        v.releaseTime = ZonedDateTime.now();
        v.time = ZonedDateTime.now();
        return v;
    }

    @Override
    public String toString() {
        return id != null ? id : "Unknown Version";
    }
}
