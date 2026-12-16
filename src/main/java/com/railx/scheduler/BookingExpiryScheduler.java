package com.railx.scheduler;

import java.sql.SQLException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.railx.service.booking.BookingExpiryService;

public class BookingExpiryScheduler {
    private static final Logger logger = LoggerFactory.getLogger(BookingExpiryScheduler.class);
    private final BookingExpiryService bookingExpiryService;
    private final ScheduledExecutorService executor;

    public BookingExpiryScheduler(BookingExpiryService bookingExpiryService) {
        this.bookingExpiryService = bookingExpiryService;

        this.executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "booking-expiry-scheduler");
            thread.setDaemon(false);
            return thread;
        });
    }

    public void start() {
        logger.info("Booking expiry scheduler started.");

        executor.scheduleWithFixedDelay(this::expireBookings,0,30,TimeUnit.SECONDS);
    }

    private void expireBookings() {
        try {
            bookingExpiryService.expirePendingBookings();
        } 
        catch (SQLException e) {
            logger.error("Scheduled booking expiry failed.", e);
        }
        catch (RuntimeException e) {
            logger.error("Unexpected error during scheduled booking expiry.", e);
        }
    }

    public void stop() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } 
        catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }

        logger.info("Booking expiry scheduler stopped.");
    }
}
