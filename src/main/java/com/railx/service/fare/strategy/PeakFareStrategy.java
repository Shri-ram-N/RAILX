package com.railx.service.fare.strategy;

import java.math.BigDecimal;

import com.railx.model.enums.TravelClass;

public class PeakFareStrategy implements FareStrategy {

    private final FareStrategy baseStrategy;

    public PeakFareStrategy(FareStrategy baseStrategy) {
        if (baseStrategy == null || baseStrategy instanceof PeakFareStrategy) throw new IllegalArgumentException("Invalid base fare strategy");
        this.baseStrategy = baseStrategy;
    }

    @Override
    public BigDecimal calculateFare(int segments, TravelClass travelClass) {
        if (segments <= 0) throw new IllegalArgumentException("Segments must be greater than zero");
        if (travelClass == null) throw new IllegalArgumentException("Travel class cannot be null");
        
        BigDecimal standardFare = baseStrategy.calculateFare(segments, travelClass);
        return standardFare.multiply(BigDecimal.valueOf(1.15)).setScale(2);
    }
}
