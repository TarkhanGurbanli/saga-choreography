package az.tarkhangurbanli.inventory.event;

import java.time.LocalDateTime;

public record InventoryReservedEvent(
        String eventId,
        String orderId,
        String productId,
        Integer quantity,
        LocalDateTime timestamp,
        String eventType
) {
    public InventoryReservedEvent(String eventId, String orderId, String productId,
                                  Integer quantity, LocalDateTime timestamp) {
        this(eventId, orderId, productId, quantity, timestamp, "InventoryReservedEvent");
    }
}
