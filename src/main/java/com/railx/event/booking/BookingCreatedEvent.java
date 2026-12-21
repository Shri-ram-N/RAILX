package com.railx.event.booking;

import com.railx.event.ApplicationEvent;

public class BookingCreatedEvent extends ApplicationEvent {
    private final Long bookingId;
    private final String pnr;
    private final Long userId;

    public BookingCreatedEvent(Long bookingId, String pnr, Long userId) {
        super();
        this.bookingId = bookingId;
        this.pnr = pnr;
        this.userId = userId;
    }

    public Long getBookingId() {
        return bookingId;
    }

    public Long getUserId() {
        return userId;
    }

    public String getPnr() {
        return pnr;
    }
}
