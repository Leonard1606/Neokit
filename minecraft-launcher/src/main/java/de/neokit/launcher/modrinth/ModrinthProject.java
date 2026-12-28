package de.neokit.launcher.modrinth;

import java.util.List;

public class ModrinthProject {
    private String slug;
    private String title;
    private String description;
    private String project_type;
    private int downloads;
    private String icon_url;
    private List<String> categories;
    private List<String> versions;
    private List<String> loaders;
    private String body;
    private String source_url;
    private String wiki_url;
    private String license_url;
    private String discord_url;
    private String client_side;
    private String server_side;
    private String date_created;
    private String date_modified;
    private String latest_release_date;

    public String getSlug() { return slug; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getProjectType() { return project_type; }
    public int getDownloads() { return downloads; }
    public String getIconUrl() { return icon_url; }
    public List<String> getCategories() { return categories; }
    public List<String> getVersions() { return versions; }
    public List<String> getLoaders() { return loaders; }
    public String getBody() { return body; }
    public String getSourceUrl() { return source_url; }
    public String getWikiUrl() { return wiki_url; }
    public String getLicenseUrl() { return license_url; }
    public String getDiscordUrl() { return discord_url; }
    public String getClientSide() { return client_side; }
    public String getServerSide() { return server_side; }
    public String getDateCreated() { return date_created; }
    public String getDateModified() { return date_modified; }
    public String getLatestReleaseDate() { return latest_release_date; }
}
