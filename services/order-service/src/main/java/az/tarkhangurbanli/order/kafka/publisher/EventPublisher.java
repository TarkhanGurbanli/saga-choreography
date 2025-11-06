package az.tarkhangurbanli.order.kafka.publisher;

import az.tarkhangurbanli.order.model.entity.outbox.OutboxEvent;
import az.tarkhangurbanli.order.service.OutboxService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@Component
@Slf4j
@RequiredArgsConstructor
public class EventPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final OutboxService outboxService;
    private final ObjectMapper objectMapper;

    private static final String ORDER_TOPIC = "order-events";

    /**
     * Periodically publish unprocessed events from outbox
     */
    @Scheduled(fixedDelay = 5000)
    public void publishPendingEvents() {
        List<OutboxEvent> unprocessedEvents = outboxService.getUnprocessedEvents();

        if (unprocessedEvents.isEmpty()) {
            return;
        }

        log.info("Publishing {} pending events", unprocessedEvents.size());

        for (OutboxEvent event : unprocessedEvents) {
            publishEvent(event);
        }
    }

    /**
     * Publish single event to Kafka
     */
    private void publishEvent(OutboxEvent event) {
        try {
            CompletableFuture<SendResult<String, String>> future = kafkaTemplate.send(
                    ORDER_TOPIC,
                    event.getAggregateId(),
                    event.getPayload()
            );

            future.whenComplete((result, exception) -> {
                if (exception == null) {
                    outboxService.markAsProcessed(event.getEventId());
                    log.info("Published event {} to topic {}",
                            event.getEventId(), ORDER_TOPIC);
                } else {
                    log.error("Failed to publish event {}",
                            event.getEventId(), exception);
                }
            });

        } catch (Exception e) {
            log.error("Error publishing event {}", event.getEventId(), e);
        }
    }

    /**
     * Cleanup old processed events (runs daily)
     */
    @Scheduled(cron = "0 0 2 * * *")
    public void cleanupOldEvents() {
        log.info("Running cleanup of old outbox events");
        outboxService.cleanupOldEvents();
    }

}
