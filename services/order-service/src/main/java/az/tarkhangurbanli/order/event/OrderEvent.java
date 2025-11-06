package az.tarkhangurbanli.order.event;


import java.time.LocalDateTime;

public sealed interface OrderEvent permits
        OrderCreatedEvent,
        PaymentProcessedEvent,
        PaymentFailedEvent,
        InventoryReservedEvent,
        InventoryFailedEvent {

    String orderId();

    String eventId();

    LocalDateTime timestamp();
}