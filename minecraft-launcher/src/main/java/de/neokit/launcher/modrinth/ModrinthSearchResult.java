package de.neokit.launcher.modrinth;

import java.util.List;

public class ModrinthSearchResult {
    private List<Hit> hits;
    private int offset;
    private int limit;
    private int total_hits;
    private int statusCode;
    private String errorMessage;

    public List<Hit> getHits() { return hits; }
    public int getOffset() { return offset; }
    public int getLimit() { return limit; }
    public int getTotalHits() { return total_hits; }
    public int getStatusCode() { return statusCode; }
    public String getErrorMessage() { return errorMessage; }
    public boolean hasError() {
        return statusCode != 0 || (errorMessage != null && !errorMessage.isBlank());
    }
    public void setStatusCode(int statusCode) { this.statusCode = statusCode; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }

    public static class Hit {
        private String slug;
        private String title;
        private String description;
        private String project_type;
        private int downloads;
        private String icon_url;
        private List<String> versions;
        private List<String> categories;
        private List<String> loaders;
        private String project_id;
        private String client_side;
        private String server_side;

        public String getSlug() { return slug; }
        public String getTitle() { return title; }
        public String getDescription() { return description; }
        public String getProjectType() { return project_type; }
        public int getDownloads() { return downloads; }
        public String getIconUrl() { return icon_url; }
        public List<String> getVersions() { return versions; }
        public List<String> getCategories() { return categories; }
        public List<String> getLoaders() { return loaders; }
        public String getProjectId() { return project_id; }
        public String getClientSide() { return client_side; }
        public String getServerSide() { return server_side; }
    }
}
