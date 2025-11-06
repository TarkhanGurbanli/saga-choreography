package az.tarkhangurbanli.notification.service;

import az.tarkhangurbanli.notification.model.enums.NotificationType;

public interface NotificationService {

    void sendNotification(String orderId, String customerId,
                          NotificationType type, String message);

    boolean isEventProcessed(String eventId);

    void markEventAsProcessed(String eventId, String eventType);

    boolean executeIdempotently(String eventId, String eventType, Runnable action);

}
