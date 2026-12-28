package de.neokit.launcher.framework.events;

public class ConfigChangeEvent {
    private final String key;
    private final Object oldValue;
    private final Object newValue;

    public ConfigChangeEvent(String key, Object oldValue, Object newValue) {
        this.key = key;
        this.oldValue = oldValue;
        this.newValue = newValue;
    }

    public String getKey() { return key; }
    public Object getOldValue() { return oldValue; }
    public Object getNewValue() { return newValue; }
}
