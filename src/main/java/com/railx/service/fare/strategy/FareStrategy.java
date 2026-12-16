package com.railx.service.fare.strategy;

import java.math.BigDecimal;

import com.railx.model.enums.TravelClass;

public interface FareStrategy {
    BigDecimal calculateFare(int segments, TravelClass travelClass);
}
