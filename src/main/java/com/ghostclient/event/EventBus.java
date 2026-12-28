package com.ghostclient.event;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Small typed publish/subscribe bus. Listeners are keyed by the exact event class.
 */
public final class EventBus {
	private static final Logger LOGGER = LoggerFactory.getLogger("GhostClient/EventBus");
	private final Map<Class<?>, List<Consumer<?>>> listeners = new ConcurrentHashMap<>();

	public <T> void subscribe(Class<T> eventType, Consumer<T> listener) {
		listeners.computeIfAbsent(eventType, key -> new CopyOnWriteArrayList<>()).add(listener);
	}

	@SuppressWarnings("unchecked")
	public <T> void post(T event) {
		List<Consumer<?>> eventListeners = listeners.get(event.getClass());
		if (eventListeners == null) {
			return;
		}
		for (Consumer<?> listener : eventListeners) {
			try {
				((Consumer<T>) listener).accept(event);
			} catch (RuntimeException e) {
				LOGGER.error("Listener failed for {}", event.getClass().getSimpleName(), e);
			}
		}
	}
}
