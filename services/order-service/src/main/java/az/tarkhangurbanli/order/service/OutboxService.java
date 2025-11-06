package az.tarkhangurbanli.order.service;

import az.tarkhangurbanli.order.event.OrderEvent;
import az.tarkhangurbanli.order.model.entity.outbox.OutboxEvent;

import java.util.List;

public interface OutboxService {

    void saveToOutbox(OrderEvent event);

    List<OutboxEvent> getUnprocessedEvents();

    void markAsProcessed(String eventId);

    void cleanupOldEvents();

}
