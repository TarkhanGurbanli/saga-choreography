package az.tarkhangurbanli.order.event;

import java.time.LocalDateTime;

public record InventoryFailedEvent(
        String eventId,
        String orderId,
        String productId,
        String reason,
        LocalDateTime timestamp
) implements OrderEvent {}
