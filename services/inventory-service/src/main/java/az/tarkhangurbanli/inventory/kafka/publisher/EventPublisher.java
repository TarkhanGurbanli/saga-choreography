package az.tarkhangurbanli.inventory.kafka.publisher;

import az.tarkhangurbanli.inventory.model.outbox.OutboxEvent;
import az.tarkhangurbanli.inventory.service.OutboxService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@Component
@RequiredArgsConstructor
@Slf4j
public class EventPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final OutboxService outboxService;

    private static final String INVENTORY_TOPIC = "inventory-events";

    @Scheduled(fixedDelay = 5000)
    public void publishPendingEvents() {
        List<OutboxEvent> unprocessedEvents = outboxService.getUnprocessedEvents();

        if (unprocessedEvents.isEmpty()) {
            return;
        }

        log.debug("Publishing {} pending inventory events", unprocessedEvents.size());

        for (OutboxEvent event : unprocessedEvents) {
            publishEvent(event);
        }
    }

    private void publishEvent(OutboxEvent outboxEvent) {
        try {
            CompletableFuture<SendResult<String, String>> future = kafkaTemplate.send(
                    INVENTORY_TOPIC,
                    outboxEvent.getAggregateId(),
                    outboxEvent.getPayload()
            );

            future.whenComplete((result, ex) -> {
                if (ex == null) {
                    outboxService.markAsProcessed(outboxEvent.getEventId());
                    log.info("Published inventory event {} to topic {}",
                            outboxEvent.getEventId(), INVENTORY_TOPIC);
                } else {
                    log.error("Failed to publish inventory event {}",
                            outboxEvent.getEventId(), ex);
                }
            });

        } catch (Exception e) {
            log.error("Error publishing inventory event {}", outboxEvent.getEventId(), e);
        }
    }

    @Scheduled(cron = "0 0 2 * * *")
    public void cleanupOldEvents() {
        log.info("Running cleanup of old inventory outbox events");
        outboxService.cleanupOldEvents();
    }

}
