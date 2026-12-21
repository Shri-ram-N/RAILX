package com.railx.event;

public class EventListenerRegistration<E extends ApplicationEvent> {
    private final Class<E> eventType;
    private final ApplicationEventListener<E> listener;

    public EventListenerRegistration(Class<E> eventType, ApplicationEventListener<E> listener) {
        this.eventType = eventType;
        this.listener = listener;
    }

    public void dispatch(ApplicationEvent event){
        if (eventType.isInstance(event)) listener.onEvent(eventType.cast(event));
        else throw new IllegalArgumentException("Invalid Event type");
    }

}
