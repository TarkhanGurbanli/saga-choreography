package az.tarkhangurbanli.inventory.service;

import az.tarkhangurbanli.inventory.model.outbox.OutboxEvent;

import java.util.List;

public interface OutboxService {

    void saveToOutbox(Object event, String aggregateId);

    List<OutboxEvent> getUnprocessedEvents();

    void markAsProcessed(String eventId);

    void cleanupOldEvents();

}
