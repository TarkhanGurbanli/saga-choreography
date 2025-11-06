package az.tarkhangurbanli.paymentservice.service.impl;

import az.tarkhangurbanli.paymentservice.model.outbox.OutboxEvent;
import az.tarkhangurbanli.paymentservice.repository.OutboxEventRepository;
import az.tarkhangurbanli.paymentservice.service.OutboxService;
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

    @Override
    @Transactional
    public void saveToOutbox(Object event, String aggregateId) {
        try {
            String eventId = extractEventId(event);
            String eventType = eventId.getClass().getSimpleName();
            String payload = objectMapper.writeValueAsString(event);

            OutboxEvent outboxEvent = OutboxEvent.builder()
                    .eventId(eventId)
                    .aggregateId(aggregateId)
                    .eventType(eventType)
                    .payload(payload)
                    .processed(false)
                    .build();

            outboxEventRepository.save(outboxEvent);
            log.info("Saved event to outbox: {}", outboxEvent);
        } catch (JsonProcessingException e) {
            log.error("Error serializing event", e);
            throw new RuntimeException("Failed to serialize event", e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<OutboxEvent> getUnprocessedEvents() {
        return outboxEventRepository.findUnprocessedEvents();
    }

    @Override
    @Transactional
    public void markAsProcessed(String eventId) {
        outboxEventRepository.findById(eventId).ifPresent(event -> {
            event.setProcessed(true);
            event.setProcessedAt(LocalDateTime.now());
            outboxEventRepository.save(event);
            log.debug("Marked outbox event {} as processed", eventId);
        });
    }

    @Transactional
    public void cleanupOldEvents() {
        LocalDateTime threshold = LocalDateTime.now().minusDays(7);
        List<OutboxEvent> oldEvents = outboxEventRepository.findProcessedEventsBefore(threshold);

        if (!oldEvents.isEmpty()) {
            outboxEventRepository.deleteAll(oldEvents);
            log.info("Cleaned up {} old outbox events", oldEvents.size());
        }
    }

    private String extractEventId(Object event) {
        try {
            var method = event.getClass().getMethod("eventId");
            return (String) method.invoke(event);
        } catch (Exception e) {
            log.error("Error extracting event ID", e);
            throw new RuntimeException("Failed to extract event ID", e);
        }
    }

}
