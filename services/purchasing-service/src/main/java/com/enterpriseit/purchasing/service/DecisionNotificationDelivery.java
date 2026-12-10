package com.enterpriseit.purchasing.service;

import com.enterpriseit.purchasing.dao.DecisionNotification;
import com.enterpriseit.purchasing.dto.DecisionNotificationMessage;
import com.enterpriseit.purchasing.repository.DecisionNotificationRepository;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
class DecisionNotificationDelivery {
    private static final Logger logger = LoggerFactory.getLogger(DecisionNotificationDelivery.class);
    private final DecisionNotificationRepository pending;
    private final RestClient notifications;

    DecisionNotificationDelivery(DecisionNotificationRepository pending, RestClient.Builder builder,
                                 @Value("${notification-service.url}") String url) {
        this.pending = pending;
        var httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        var factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(3));
        notifications = builder.baseUrl(url).requestFactory(factory).build();
    }

    @Scheduled(fixedDelayString = "${notification-service.poll-interval-ms:5000}")
    void deliverPending() {
        for (DecisionNotification item : pending.findTop20ByNextAttemptAtLessThanEqualOrderByNextAttemptAtAscIdAsc(now())) {
            deliver(item);
        }
    }

    private void deliver(DecisionNotification item) {
        try {
            notifications.post().uri("/api/notifications")
                    .body(new DecisionNotificationMessage(item.getCompanyId(), item.getEmployeeId(),
                            item.getId(), item.getMessage()))
                    .retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.Conflict alreadyDelivered) {
            // Notifications deduplicates by company, employee, and event ID.
        } catch (RestClientException failure) {
            item.retryAt(now().plusSeconds(30));
            pending.save(item);
            logger.warn("Will retry purchase decision notification {}: {}", item.getId(),
                    failure.getClass().getSimpleName());
            return;
        }
        pending.deleteById(item.getId());
    }

    private static OffsetDateTime now() {
        return OffsetDateTime.now(ZoneOffset.UTC);
    }
}
