package com.railx.event;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ApplicationEventPublisher {
    private static final Logger logger = LoggerFactory.getLogger(ApplicationEventPublisher.class);
    private final EventExecutor exec;
    private final Map<Class<? extends ApplicationEvent>, CopyOnWriteArrayList<EventListenerRegistration<?>>> map = new ConcurrentHashMap<>();

    public ApplicationEventPublisher(EventExecutor exec) {
        this.exec = exec;
    }

    public <E extends ApplicationEvent> void register(Class<E> event, ApplicationEventListener<E> listener){
        EventListenerRegistration<E> eventListenerRegistration = new EventListenerRegistration<>(event, listener);

        CopyOnWriteArrayList<EventListenerRegistration<?>> list =  map.computeIfAbsent(event, key -> new CopyOnWriteArrayList<>());

        list.add(eventListenerRegistration);
    }

    public <E extends ApplicationEvent> void publish(E event) {
        Class<? extends ApplicationEvent> eventType = event.getClass();

        CopyOnWriteArrayList<EventListenerRegistration<?>> list = map.get(eventType);
        if (list == null || list.isEmpty()) return;

        for (EventListenerRegistration<?> e : list){
            exec.execute(() -> {
                try {
                    e.dispatch(event);
                } 
                catch (Exception e1) {
                    logger.error("Failed to dispatch event of type: {}", eventType.getSimpleName(), e1);
                }
            }); 
        }
    }
}
