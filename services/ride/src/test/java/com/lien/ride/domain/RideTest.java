package com.lien.ride.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class RideTest {

    private Ride sampleRide(UUID customerId) {
        return new Ride(
                UUID.randomUUID(), customerId, UUID.randomUUID(), "idem-1",
                VehicleType.SEDAN, 19.0760, 72.8777, 19.1663, 72.8526, 25570, "INR");
    }

    @Test
    void happyPathTransitionsToCompleted() {
        UUID customer = UUID.randomUUID();
        UUID partner = UUID.randomUUID();
        Ride ride = sampleRide(customer);

        assertEquals(RideStatus.ACCEPTED, ride.apply(RideAction.ACCEPT, partner, "PARTNER", null));
        assertEquals(RideStatus.DRIVER_ARRIVED, ride.apply(RideAction.ARRIVE, partner, "PARTNER", null));
        assertEquals(RideStatus.IN_PROGRESS, ride.apply(RideAction.START, partner, "PARTNER", null));
        assertEquals(RideStatus.COMPLETED, ride.apply(RideAction.COMPLETE, partner, "PARTNER", null));
    }

    @Test
    void cannotSkipStatesOrCancelWhenCompleted() {
        UUID customer = UUID.randomUUID();
        UUID partner = UUID.randomUUID();
        Ride ride = sampleRide(customer);

        assertThrows(IllegalStateException.class,
                () -> ride.apply(RideAction.COMPLETE, partner, "PARTNER", null));

        ride.apply(RideAction.ACCEPT, partner, "PARTNER", null);
        ride.apply(RideAction.ARRIVE, partner, "PARTNER", null);
        ride.apply(RideAction.START, partner, "PARTNER", null);
        assertThrows(IllegalStateException.class,
                () -> ride.apply(RideAction.CANCEL, customer, "CUSTOMER", "Changed mind"));
    }

    @Test
    void otherCustomerCannotCancelRide() {
        Ride ride = sampleRide(UUID.randomUUID());
        assertThrows(SecurityException.class,
                () -> ride.apply(RideAction.CANCEL, UUID.randomUUID(), "CUSTOMER", "Not mine"));
    }
}