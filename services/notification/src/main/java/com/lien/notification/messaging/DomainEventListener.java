package com.lien.notification.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class DomainEventListener {

    private static final Logger log = LoggerFactory.getLogger(DomainEventListener.class);

    @RabbitListener(queues = RabbitMqConfig.NOTIFICATION_QUEUE)
    public void onEvent(Message message) {
        String routingKey = message.getMessageProperties().getReceivedRoutingKey();
        log.info("Notification listener received event key={} bytes={}",
                routingKey, message.getBody() != null ? message.getBody().length : 0);
    }
}