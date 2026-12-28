package de.neokit.launcher.loader;

import java.nio.file.Path;
import java.nio.file.Paths;

public class InstalledLoader {

    private String loaderName;
    private String version;
    private String mcVersion;
    private String path;
    private String mainClass;
    private long installedAt;
    private boolean valid = true;

    public InstalledLoader() {
    }

    public InstalledLoader(String loaderName, String version, String mcVersion, String path, String mainClass) {
        this.loaderName = loaderName;
        this.version = version;
        this.mcVersion = mcVersion;
        this.path = path;
        this.mainClass = mainClass;
        this.installedAt = System.currentTimeMillis();
    }

    public String getLoaderName() {
        return loaderName;
    }

    public void setLoaderName(String loaderName) {
        this.loaderName = loaderName;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getMcVersion() {
        return mcVersion;
    }

    public void setMcVersion(String mcVersion) {
        this.mcVersion = mcVersion;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getMainClass() {
        return mainClass;
    }

    public void setMainClass(String mainClass) {
        this.mainClass = mainClass;
    }

    public long getInstalledAt() {
        return installedAt;
    }

    public void setInstalledAt(long installedAt) {
        this.installedAt = installedAt;
    }

    public boolean isValid() {
        return valid;
    }

    public void setValid(boolean valid) {
        this.valid = valid;
    }

    public Path toPath() {
        return path == null ? null : Paths.get(path);
    }

    @Override
    public String toString() {
        return loaderName + " " + version + " (" + mcVersion + ")";
    }
}
