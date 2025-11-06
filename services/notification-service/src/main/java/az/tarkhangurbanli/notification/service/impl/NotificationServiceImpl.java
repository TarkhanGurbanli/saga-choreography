package az.tarkhangurbanli.notification.service.impl;

import az.tarkhangurbanli.notification.model.entity.Notification;
import az.tarkhangurbanli.notification.model.entity.ProcessedEvent;
import az.tarkhangurbanli.notification.model.enums.NotificationType;
import az.tarkhangurbanli.notification.repository.NotificationRepository;
import az.tarkhangurbanli.notification.repository.ProcessedEventRepository;
import az.tarkhangurbanli.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@Slf4j
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final ProcessedEventRepository processedEventRepository;

    @Override
    @Transactional
    public void sendNotification(String orderId, String customerId,
                                 NotificationType type, String message) {
        Notification notification = Notification.builder()
                .orderId(orderId)
                .customerId(customerId)
                .type(type)
                .message(message)
                .sent(true)
                .sentAt(LocalDateTime.now())
                .build();

        notificationRepository.save(notification);

        // Simulate sending notification (email, SMS, push notification, etc.)
        log.info("📧 NOTIFICATION SENT: {} - Order: {} - {}", type, orderId, message);
    }

    @Override
    public boolean isEventProcessed(String eventId) {
        return processedEventRepository.existsByEventId(eventId);
    }

    @Override
    @Transactional
    public void markEventAsProcessed(String eventId, String eventType) {
        if (!isEventProcessed(eventId)) {
            ProcessedEvent processedEvent = ProcessedEvent.builder()
                    .eventId(eventId)
                    .eventType(eventType)
                    .build();

            processedEventRepository.save(processedEvent);
        }
    }

    @Override
    @Transactional
    public boolean executeIdempotently(String eventId, String eventType, Runnable action) {
        if (isEventProcessed(eventId)) {
            log.info("Event {} already processed, skipping notification", eventId);
            return false;
        }

        try {
            action.run();
            markEventAsProcessed(eventId, eventType);
            return true;
        } catch (Exception e) {
            log.error("Error executing notification for event {}", eventId, e);
            throw e;
        }
    }

}
