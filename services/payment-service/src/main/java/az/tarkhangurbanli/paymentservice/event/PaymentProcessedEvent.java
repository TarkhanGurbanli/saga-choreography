package az.tarkhangurbanli.paymentservice.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentProcessedEvent(
        String eventId,
        String orderId,
        String paymentId,
        BigDecimal amount,
        LocalDateTime timestamp,
        String eventType
) {
    public PaymentProcessedEvent(String eventId, String orderId, String paymentId,
                                 BigDecimal amount, LocalDateTime timestamp) {
        this(eventId, orderId, paymentId, amount, timestamp, "PaymentProcessedEvent");
    }
}
