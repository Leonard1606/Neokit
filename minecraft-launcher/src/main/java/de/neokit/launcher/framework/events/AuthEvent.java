package de.neokit.launcher.framework.events;

public class AuthEvent {
    private final Type type;
    private final String username;
    private final boolean success;

    public enum Type { LOGIN, LOGOUT, REFRESH, FAILED }

    public AuthEvent(Type type, String username, boolean success) {
        this.type = type;
        this.username = username;
        this.success = success;
    }

    public Type getType() { return type; }
    public String getUsername() { return username; }
    public boolean isSuccess() { return success; }
}
