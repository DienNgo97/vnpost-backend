package vn.vnpost.map.mapsvc.outbox;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;

/**
 * Scheduled job 1 of 9: pushes new outbox events to moderation-service every 10 seconds.
 * A failed event stays NEW and is retried on the next run; after app.outbox.max-attempts it becomes FAILED.
 */
@Component
public class OutboxPublisherJob {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisherJob.class);

    private final OutboxRepository repository;
    private final OutboxProperties props;
    private final CircuitBreaker breaker;
    private final RestClient http;

    public OutboxPublisherJob(OutboxRepository repository, OutboxProperties props, CircuitBreakerRegistry breakers) {
        this.repository = repository;
        this.props = props;
        this.breaker = breakers.circuitBreaker("moderation");
        this.http = props.moderationUrl() == null ? null : RestClient.builder().baseUrl(props.moderationUrl()).build();
    }

    @Scheduled(fixedDelayString = "${app.outbox.interval:10s}")
    @Transactional
    public void publish() {
        if (!props.publishEnabled() || http == null) {
            return;
        }
        List<OutboxEvent> batch = repository.findByStatusOrderByIdAsc(OutboxEvent.Status.NEW, PageRequest.of(0, props.batchSize()));
        for (OutboxEvent event : batch) {
            try {
                breaker.executeRunnable(() -> send(event));
                event.markSent();
            } catch (RuntimeException ex) {
                event.markFailedAttempt(ex.toString(), props.maxAttempts());
                log.warn("Outbox event {} not delivered (attempt {}): {}", event.getId(), event.getAttempts(), ex.toString());
                // Keep order: stop this run and retry from the same event next time.
                break;
            }
        }
    }

    private void send(OutboxEvent event) {
        http.post()
                .uri("/internal/cases")
                .header("X-Internal-Token", props.internalToken())
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "eventId", event.getId(),
                        "eventType", event.getEventType(),
                        "aggregateType", event.getAggregateType(),
                        "aggregateId", event.getAggregateId(),
                        "payload", event.getPayload()))
                .retrieve()
                .toBodilessEntity();
    }
}
