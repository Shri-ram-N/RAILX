package com.railx.service.fare;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Objects;

import com.railx.model.enums.TravelClass;
import com.railx.service.fare.strategy.FareStrategy;

public class FareService {
    private final FareStrategy standardFareStrategy;
    private final FareStrategy peakFareStrategy;

    public FareService(FareStrategy standardFareStrategy, FareStrategy peakFareStrategy) {
        this.standardFareStrategy = Objects.requireNonNull(standardFareStrategy, "Standard fare strategy cannot be null");
        this.peakFareStrategy = Objects.requireNonNull(peakFareStrategy, "Peak fare strategy cannot be null");
    }

    public BigDecimal calculateFare(LocalDate journeyDate,int segments,TravelClass travelClass){
        Objects.requireNonNull(journeyDate, "Journey date cannot be null");
        if (segments <= 0) throw new IllegalArgumentException("Segments must be greater than zero");
        if (travelClass == null) throw new IllegalArgumentException("Travel class cannot be null");

        DayOfWeek day = journeyDate.getDayOfWeek();
        if (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY)  return peakFareStrategy.calculateFare(segments, travelClass);
        else return standardFareStrategy.calculateFare(segments, travelClass);
    }
}
