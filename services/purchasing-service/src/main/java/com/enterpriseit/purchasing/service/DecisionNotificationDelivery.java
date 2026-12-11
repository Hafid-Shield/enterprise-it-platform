package com.enterpriseit.purchasing.service;

import com.enterpriseit.purchasing.dao.DecisionNotification;
import com.enterpriseit.purchasing.dto.DecisionNotificationMessage;
import com.enterpriseit.purchasing.repository.DecisionNotificationRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
class DecisionNotificationDelivery {
    private static final Logger logger = LoggerFactory.getLogger(DecisionNotificationDelivery.class);
    private static final String QUEUE = "enterprise-it.notifications.v1";

    private final DecisionNotificationRepository pending;
    private final RabbitTemplate rabbit;
    private final ObjectMapper json;

    DecisionNotificationDelivery(DecisionNotificationRepository pending, RabbitTemplate rabbit, ObjectMapper json) {
        this.pending = pending;
        this.rabbit = rabbit;
        this.json = json;
    }

    @Scheduled(fixedDelayString = "${notification-service.poll-interval-ms:5000}")
    void deliverPending() {
        for (DecisionNotification item : pending.findTop20ByNextAttemptAtLessThanEqualOrderByNextAttemptAtAscIdAsc(now())) {
            try {
                publish(item);
                pending.deleteById(item.getId());
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return;
            } catch (AmqpException | JsonProcessingException | ExecutionException | TimeoutException failure) {
                pending.reschedule(item.getId(), now().plusSeconds(30));
                logger.warn("Will retry notification {}: {}", item.getId(), failure.toString());
                return;
            }
        }
    }

    private void publish(DecisionNotification item)
            throws JsonProcessingException, InterruptedException, ExecutionException, TimeoutException {
        var event = new DecisionNotificationMessage(item.getCompanyId(), item.getEmployeeId(), item.getId(), item.getMessage());
        var message = MessageBuilder.withBody(json.writeValueAsBytes(event))
                .setContentType("application/json")
                .setDeliveryMode(org.springframework.amqp.core.MessageDeliveryMode.PERSISTENT)
                .build();
        var correlation = new CorrelationData();
        rabbit.send("", QUEUE, message, correlation);
        var confirm = correlation.getFuture().get(5, TimeUnit.SECONDS);
        if (!confirm.isAck() || correlation.getReturned() != null) {
            throw new AmqpException("RabbitMQ did not accept and route the notification");
        }
    }

    private static OffsetDateTime now() {
        return OffsetDateTime.now(ZoneOffset.UTC);
    }
}
