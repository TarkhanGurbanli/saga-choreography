package az.tarkhangurbanli.inventory.event;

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

}
