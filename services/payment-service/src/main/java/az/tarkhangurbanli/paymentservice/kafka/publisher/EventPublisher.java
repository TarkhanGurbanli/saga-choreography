package az.tarkhangurbanli.paymentservice.kafka.publisher;

import az.tarkhangurbanli.paymentservice.model.outbox.OutboxEvent;
import az.tarkhangurbanli.paymentservice.service.OutboxService;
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

    private static final String PAYMENT_TOPIC = "payment-events";

    @Scheduled(fixedDelay = 5000)
    public void publishPendingEvents() {
        List<OutboxEvent> unprocessedEvents = outboxService.getUnprocessedEvents();

        if (unprocessedEvents.isEmpty()) {
            return;
        }

        log.debug("Publishing {} pending payment events", unprocessedEvents.size());

        for (OutboxEvent event : unprocessedEvents) {
            publishEvent(event);
        }
    }

    private void publishEvent(OutboxEvent outboxEvent) {
        try {
            CompletableFuture<SendResult<String, String>> future = kafkaTemplate.send(
                    PAYMENT_TOPIC,
                    outboxEvent.getAggregateId(),
                    outboxEvent.getPayload()
            );

            future.whenComplete((result, ex) -> {
                if (ex == null) {
                    outboxService.markAsProcessed(outboxEvent.getEventId());
                    log.info("Published payment event {} to topic {}",
                            outboxEvent.getEventId(), PAYMENT_TOPIC);
                } else {
                    log.error("Failed to publish payment event {}",
                            outboxEvent.getEventId(), ex);
                }
            });

        } catch (Exception e) {
            log.error("Error publishing payment event {}", outboxEvent.getEventId(), e);
        }
    }

    @Scheduled(cron = "0 0 2 * * *")
    public void cleanupOldEvents() {
        log.info("Running cleanup of old payment outbox events");
        outboxService.cleanupOldEvents();
    }

}
