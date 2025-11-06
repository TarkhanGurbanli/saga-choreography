package az.tarkhangurbanli.paymentservice.event;

import java.time.LocalDateTime;

public record PaymentFailedEvent(
        String eventId,
        String orderId,
        String reason,
        LocalDateTime timestamp,
        String eventType
) {
    public PaymentFailedEvent(String eventId, String orderId, String reason,
                              LocalDateTime timestamp) {
        this(eventId, orderId, reason, timestamp, "PaymentFailedEvent");
    }
}
