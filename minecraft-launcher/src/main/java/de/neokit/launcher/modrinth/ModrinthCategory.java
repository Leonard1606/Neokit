package de.neokit.launcher.modrinth;

import java.util.List;

public class ModrinthCategory {
    private String name;
    private String icon;
    private List<String> project_types;

    public String getName() { return name; }
    public String getIcon() { return icon; }
    public List<String> getProjectTypes() { return project_types; }
}
