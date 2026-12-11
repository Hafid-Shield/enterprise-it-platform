package com.enterpriseit.notification.service;

import com.enterpriseit.notification.dto.NotificationDtos.Create;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Validator;
import java.io.IOException;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

@Component
class NotificationConsumer {
    private static final String QUEUE = "enterprise-it.notifications.v1";
    private static final String FAILED_QUEUE = "enterprise-it.notifications.failed.v1";

    private final NotificationService notifications;
    private final ObjectMapper json;
    private final Validator validator;

    NotificationConsumer(NotificationService notifications, ObjectMapper json, Validator validator) {
        this.notifications = notifications;
        this.json = json;
        this.validator = validator;
    }

    @Bean
    Queue notificationQueue() {
        return QueueBuilder.durable(QUEUE)
                .deadLetterExchange("")
                .deadLetterRoutingKey(FAILED_QUEUE)
                .build();
    }

    @Bean
    Queue failedNotificationQueue() {
        return QueueBuilder.durable(FAILED_QUEUE).build();
    }

    @RabbitListener(queues = QUEUE)
    void receive(Message message) {
        Create event;
        try {
            event = json.readValue(message.getBody(), Create.class);
        } catch (IOException invalid) {
            throw new AmqpRejectAndDontRequeueException("Invalid notification JSON", invalid);
        }
        if (event == null || !validator.validate(event).isEmpty()) {
            throw new AmqpRejectAndDontRequeueException("Invalid notification fields");
        }
        notifications.receive(event);
    }
}
