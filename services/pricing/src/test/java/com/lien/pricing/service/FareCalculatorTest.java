package com.lien.pricing.service;

import static org.junit.jupiter.api.Assertions.*;

import com.lien.pricing.domain.FareRule;
import java.lang.reflect.Field;
import org.junit.jupiter.api.Test;

class FareCalculatorTest {

    private FareRule bikeRule() throws Exception {
        var ctor = FareRule.class.getDeclaredConstructor();
        ctor.setAccessible(true);
        FareRule rule = ctor.newInstance();
        rule.updateRates(2000, 700, 100, 3000);
        Field currency = FareRule.class.getDeclaredField("currency");
        currency.setAccessible(true);
        currency.set(rule, "INR");
        return rule;
    }

    @Test
    void enforcesMinimumFareForZeroDistance() throws Exception {
        var calc = new FareCalculator();
        var est = calc.calculate(bikeRule(), 19.0760, 72.8777, 19.0760, 72.8777);
        assertEquals(3, est.durationMinutes());
        assertEquals(3000, est.amountMinor());
    }

    @Test
    void calculatesPositiveFareForMumbaiTrip() throws Exception {
        var calc = new FareCalculator();
        // ~10 km trip within Mumbai
        var est = calc.calculate(bikeRule(), 19.0760, 72.8777, 19.1663, 72.8526);
        assertTrue(est.distanceKm().doubleValue() > 9.0 && est.distanceKm().doubleValue() < 12.0);
        assertTrue(est.amountMinor() > 3000);
    }
}