package de.neokit.launcher.framework;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ConcurrentHashMap;

public class EventBus {

    private static final EventBus INSTANCE = new EventBus();
    private final Map<Class<?>, List<EventHandler<?>>> handlers = new ConcurrentHashMap<>();

    private EventBus() {}

    public static EventBus getInstance() {
        return INSTANCE;
    }

    public <T> void subscribe(Class<T> eventType, EventHandler<T> handler) {
        handlers.computeIfAbsent(eventType, k -> new CopyOnWriteArrayList<>()).add(handler);
    }

    public <T> void unsubscribe(Class<T> eventType, EventHandler<T> handler) {
        List<EventHandler<?>> list = handlers.get(eventType);
        if (list != null) {
            list.remove(handler);
        }
    }

    @SuppressWarnings("unchecked")
    public <T> void post(T event) {
        List<EventHandler<?>> list = handlers.get(event.getClass());
        if (list != null) {
            for (EventHandler<?> handler : list) {
                ((EventHandler<T>) handler).onEvent(event);
            }
        }
    }

    public interface EventHandler<T> {
        void onEvent(T event);
    }
}
