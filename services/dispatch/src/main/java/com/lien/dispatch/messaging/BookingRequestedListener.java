package com.lien.dispatch.messaging;

import com.lien.dispatch.api.DispatchDtos.BookingRequestedEvent;
import com.lien.dispatch.api.DispatchDtos.CreateOffersRequest;
import com.lien.dispatch.service.DispatchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class BookingRequestedListener {

    private static final Logger log = LoggerFactory.getLogger(BookingRequestedListener.class);
    private final DispatchService dispatchService;

    public BookingRequestedListener(DispatchService dispatchService) {
        this.dispatchService = dispatchService;
    }

    @RabbitListener(queues = RabbitMqConfig.DISPATCH_QUEUE)
    public void onBookingRequested(BookingRequestedEvent event) {
        log.info("Received booking.requested for bookingId={} vehicle={}", event.bookingId(), event.vehicleType());
        dispatchService.createOffers(
                new CreateOffersRequest(
                        event.bookingId(), event.serviceType(), event.vehicleType(),
                        event.pickupLat(), event.pickupLon()
                ),
                event.bearerToken()
        );
    }
}