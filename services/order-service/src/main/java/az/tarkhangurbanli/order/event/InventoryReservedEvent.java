package az.tarkhangurbanli.order.event;

import java.time.LocalDateTime;

public record InventoryReservedEvent(
        String eventId,
        String orderId,
        String productId,
        Integer quantity,
        LocalDateTime timestamp
) implements OrderEvent {}
