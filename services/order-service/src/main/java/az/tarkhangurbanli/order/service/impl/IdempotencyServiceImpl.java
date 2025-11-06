package az.tarkhangurbanli.order.service.impl;

import az.tarkhangurbanli.order.model.entity.ProcessedEvent;
import az.tarkhangurbanli.order.repository.ProcessedEventRepository;
import az.tarkhangurbanli.order.service.IdempotencyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class IdempotencyServiceImpl implements IdempotencyService {

    private final ProcessedEventRepository processedEventRepository;

    /**
     * Check if event has been processed before
     */
    @Override
    public boolean isEventProcessed(String eventId) {
        return processedEventRepository.existsByEventId(eventId);
    }

    /**
     * Mark event as processed
     */
    @Override
    public void markEventAsProcessed(String eventId, String eventType, String aggregateId) {
        if (!isEventProcessed(eventId)) {
            ProcessedEvent processedEvent = ProcessedEvent.builder()
                    .eventId(eventId)
                    .eventType(eventType)
                    .aggregateId(aggregateId)
                    .build();
            processedEventRepository.save(processedEvent);
            log.info("Marked event {} as processed", eventId);
        }
    }

    /**
     * Execute action only if event hasn't been processed
     */
    @Override
    public boolean executeIdempotently(String eventId, String eventType, String aggregateId, Runnable action) {
        if (isEventProcessed(eventId)) {
            log.info("Event {} already processed, skipping", eventId);
            return false;
        }

        try {
            action.run();
            markEventAsProcessed(eventId, eventType, aggregateId);
            return true;
        } catch (Exception e) {
            log.error("Error executing idempotent action for event {}", eventId, e);
            throw e;
        }
    }

}
