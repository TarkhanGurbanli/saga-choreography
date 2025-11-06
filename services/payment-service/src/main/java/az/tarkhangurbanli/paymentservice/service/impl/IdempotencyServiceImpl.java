package az.tarkhangurbanli.paymentservice.service.impl;

import az.tarkhangurbanli.paymentservice.model.entity.ProcessedEvent;
import az.tarkhangurbanli.paymentservice.repository.ProcessedEventRepository;
import az.tarkhangurbanli.paymentservice.service.IdempotencyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
@RequiredArgsConstructor
public class IdempotencyServiceImpl implements IdempotencyService {

    private final ProcessedEventRepository processedEventRepository;

    @Override
    public boolean isEventProcessed(String eventId) {
        return processedEventRepository.existsByEventId(eventId);
    }

    @Override
    @Transactional
    public void markEventAsProcessed(String eventId, String eventType, String aggregateId) {
        if (!isEventProcessed(eventId)) {
            ProcessedEvent processedEvent = ProcessedEvent.builder()
                    .eventId(eventId)
                    .eventType(eventType)
                    .aggregateId(aggregateId)
                    .build();

            processedEventRepository.save(processedEvent);
            log.debug("Marked event {} as processed", eventId);
        }
    }

    @Override
    @Transactional
    public boolean executeIdempotently(String eventId, String eventType,
                                       String aggregateId, Runnable action) {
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
