package az.tarkhangurbanli.inventory.event;

import java.time.LocalDateTime;

public record InventoryFailedEvent(
        String eventId,
        String orderId,
        String productId,
        String reason,
        LocalDateTime timestamp,
        String eventType
) {
    public InventoryFailedEvent(String eventId, String orderId, String productId,
                                String reason, LocalDateTime timestamp) {
        this(eventId, orderId, productId, reason, timestamp, "InventoryFailedEvent");
    }
}
