package de.neokit.launcher.framework;

import java.util.HashMap;
import java.util.Map;

public class ServiceRegistry {

    private static final ServiceRegistry INSTANCE = new ServiceRegistry();
    private final Map<Class<?>, Object> services = new HashMap<>();

    private ServiceRegistry() {}

    public static ServiceRegistry getInstance() {
        return INSTANCE;
    }

    @SuppressWarnings("unchecked")
    public <T> T get(Class<T> type) {
        T service = (T) services.get(type);
        if (service == null) {
            throw new IllegalStateException("No service registered for " + type.getName());
        }
        return service;
    }

    public <T> void register(Class<T> type, T instance) {
        services.put(type, instance);
    }

    public <T> void registerSingleton(T instance) {
        services.put(instance.getClass(), instance);
    }
}
