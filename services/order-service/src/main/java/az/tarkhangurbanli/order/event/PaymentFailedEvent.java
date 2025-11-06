package az.tarkhangurbanli.order.event;

import java.time.LocalDateTime;

public record PaymentFailedEvent(
        String eventId,
        String orderId,
        String reason,
        LocalDateTime timestamp
) implements OrderEvent {

}
