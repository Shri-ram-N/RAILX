package com.railx.event;

public interface ApplicationEventListener<E extends ApplicationEvent> {
    void onEvent(E event);
}
