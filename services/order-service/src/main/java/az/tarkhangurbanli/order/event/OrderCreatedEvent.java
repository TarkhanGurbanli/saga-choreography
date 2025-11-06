package az.tarkhangurbanli.order.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrderCreatedEvent(
        String eventId,
        String orderId,
        String customerId,
        String productId,
        Integer quantity,
        BigDecimal amount,
        LocalDateTime timestamp
) implements OrderEvent {
}
