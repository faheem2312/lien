package com.lien.dispatch.messaging;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMqConfig {

    public static final String EVENTS_EXCHANGE = "lien.events";
    public static final String DLX_EXCHANGE = "lien.events.dlx";
    public static final String BOOKING_REQUESTED_KEY = "booking.requested";
    public static final String DISPATCH_QUEUE = "dispatch.booking.requested.q";
    public static final String DISPATCH_DLQ = "dispatch.booking.requested.dlq";
    public static final String DISPATCH_ASSIGNED_KEY = "dispatch.assigned";

    @Bean
    public TopicExchange eventsExchange() {
        return new TopicExchange(EVENTS_EXCHANGE, true, false);
    }

    @Bean
    public DirectExchange deadLetterExchange() {
        return new DirectExchange(DLX_EXCHANGE, true, false);
    }

    @Bean
    public Queue dispatchQueue() {
        return QueueBuilder.durable(DISPATCH_QUEUE)
                .quorum()
                .withArgument("x-dead-letter-exchange", DLX_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", DISPATCH_DLQ)
                .build();
    }

    @Bean
    public Queue dispatchDlq() {
        return QueueBuilder.durable(DISPATCH_DLQ).quorum().build();
    }

    @Bean
    public Binding dispatchBinding(Queue dispatchQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(dispatchQueue).to(eventsExchange).with(BOOKING_REQUESTED_KEY);
    }

    @Bean
    public Binding dispatchDlqBinding(Queue dispatchDlq, DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(dispatchDlq).to(deadLetterExchange).with(DISPATCH_DLQ);
    }
}