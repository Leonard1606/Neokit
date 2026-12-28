package de.neokit.launcher.modrinth;

import java.util.List;
import java.util.Map;

public class ModrinthVersion {
    private String id;
    private String project_id;
    private String name;
    private String version_number;
    private String changelog;
    private String date_published;
    private int downloads;
    private String status;
    private List<String> game_versions;
    private List<String> loaders;
    private List<ModFile> files;
    private List<Dependency> dependencies;

    public String getId() { return id; }
    public String getProjectId() { return project_id; }
    public String getName() { return name; }
    public String getVersionNumber() { return version_number; }
    public String getChangelog() { return changelog; }
    public String getDatePublished() { return date_published; }
    public int getDownloads() { return downloads; }
    public String getStatus() { return status; }
    public List<String> getGameVersions() { return game_versions != null ? game_versions : List.of(); }
    public List<String> getLoaders() { return loaders != null ? loaders : List.of(); }
    public List<ModFile> getFiles() { return files != null ? files : List.of(); }
    public List<Dependency> getDependencies() { return dependencies; }

    public static class ModFile {
        private String url;
        private String filename;
        private boolean primary;
        private Map<String, String> hashes;
        private long size;

        public String getUrl() { return url; }
        public String getFilename() { return filename; }
        public boolean isPrimary() { return primary; }
        public Map<String, String> getHashes() { return hashes; }
        public long getSize() { return size; }
    }

    public static class Dependency {
        private String project_id;
        private String version_id;
        private String dependency_type;

        public String getProjectId() { return project_id; }
        public String getVersionId() { return version_id; }
        public String getDependencyType() { return dependency_type; }
    }
}
