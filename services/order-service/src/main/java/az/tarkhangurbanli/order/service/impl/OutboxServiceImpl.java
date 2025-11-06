package az.tarkhangurbanli.order.service.impl;

import az.tarkhangurbanli.order.event.OrderEvent;
import az.tarkhangurbanli.order.model.entity.outbox.OutboxEvent;
import az.tarkhangurbanli.order.repository.OutboxEventRepository;
import az.tarkhangurbanli.order.service.OutboxService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class OutboxServiceImpl implements OutboxService {

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    /**
     * Save event to outbox table
     */
    @Override
    @Transactional
    public void saveToOutbox(OrderEvent event) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            OutboxEvent outboxEvent = OutboxEvent.builder()
                    .eventId(event.eventId())
                    .aggregateId(event.orderId())
                    .eventType(event.getClass().getSimpleName())
                    .payload(payload)
                    .build();
            outboxEventRepository.save(outboxEvent);
            log.info("Saved event {} to outbox", event.eventId());
        } catch (JsonProcessingException e) {
            log.error("Error serializing event {}", event.eventId(), e);
            throw new RuntimeException("Failed to serialize event", e);
        }
    }

    /**
     * Get unprocessed events
     */
    @Override
    @Transactional(readOnly = true)
    public List<OutboxEvent> getUnprocessedEvents() {
        return outboxEventRepository.findUnprocessedEvents();
    }

    /**
     * Mark event as processed
     */
    @Override
    @Transactional
    public void markAsProcessed(String eventId) {
        outboxEventRepository.findById(eventId).ifPresent(event -> {
            event.setProcessed(true);
            event.setProcessedAt(LocalDateTime.now());
            outboxEventRepository.save(event);
            log.info("Marked outbox event {} as processed", eventId);
        });
    }

    /**
     * Clean up old processed events (older than 7 days)
     */
    @Override
    @Transactional
    public void cleanupOldEvents() {
        LocalDateTime threshold = LocalDateTime.now().minusDays(7);
        List<OutboxEvent> oldEvents = outboxEventRepository.findProcessedEventsBefore(threshold);

        if (!oldEvents.isEmpty()) {
            outboxEventRepository.deleteAll(oldEvents);
            log.info("Cleaned up {} old outbox events", oldEvents.size());
        }
    }

}
