package com.railx.service.fare.strategy;

import java.math.BigDecimal;

import com.railx.model.enums.TravelClass;

public class StandardFareStrategy implements FareStrategy {

    @Override
    public BigDecimal calculateFare(int segments, TravelClass travelClass) {
        if (segments <= 0) throw new IllegalArgumentException("Segments must be greater than zero");
        if (travelClass == null) throw new IllegalArgumentException("Travel class cannot be null");

        BigDecimal multiplier = switch (travelClass) {
            case SL -> BigDecimal.ONE;
            case THREE_AC -> BigDecimal.valueOf(2.0);
            case TWO_AC -> BigDecimal.valueOf(2.8);
            case FIRST_AC -> BigDecimal.valueOf(4.0);
            case SECOND_SITTING -> BigDecimal.valueOf(0.7);
        };

        BigDecimal fare = BigDecimal.valueOf(segments).multiply(BigDecimal.valueOf(40)).multiply(multiplier);
        return fare.setScale(2);
    }
}
