package com.lien.delivery.domain;

import java.math.BigDecimal;

public enum VehicleType {
    BIKE(new BigDecimal("15.00")),
    AUTO(new BigDecimal("80.00")),
    SEDAN(new BigDecimal("150.00")),
    SUV(new BigDecimal("300.00"));

    private final BigDecimal maxWeightKg;

    VehicleType(BigDecimal maxWeightKg) {
        this.maxWeightKg = maxWeightKg;
    }

    public BigDecimal getMaxWeightKg() {
        return maxWeightKg;
    }

    public boolean canCarry(BigDecimal weightKg) {
        return weightKg != null && weightKg.compareTo(maxWeightKg) <= 0;
    }
}