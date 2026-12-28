package de.neokit.launcher.framework.events;

public class LaunchEvent {
    private final String versionId;
    private final boolean success;
    private final String errorMessage;

    public LaunchEvent(String versionId, boolean success, String errorMessage) {
        this.versionId = versionId;
        this.success = success;
        this.errorMessage = errorMessage;
    }

    public String getVersionId() { return versionId; }
    public boolean isSuccess() { return success; }
    public String getErrorMessage() { return errorMessage; }
}
