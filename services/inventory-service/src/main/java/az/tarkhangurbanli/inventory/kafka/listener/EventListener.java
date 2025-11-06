package az.tarkhangurbanli.inventory.kafka.listener;

import az.tarkhangurbanli.inventory.event.OrderCreatedEvent;
import az.tarkhangurbanli.inventory.event.PaymentProcessedEvent;
import az.tarkhangurbanli.inventory.service.IdempotencyService;
import az.tarkhangurbanli.inventory.service.InventoryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class EventListener {

    private final InventoryService inventoryService;
    private final IdempotencyService idempotencyService;
    private final ObjectMapper objectMapper;

    /**
     * Listen to order events to cache product information
     */
    @KafkaListener(topics = "order-events", groupId = "inventory-service-group")
    public void handleOrderEvent(@Payload String message,
                                 @Header(KafkaHeaders.RECEIVED_KEY) String key,
                                 Acknowledgment acknowledgment) {
        try {
            log.debug("Received order event: {}", message);

            OrderCreatedEvent event = objectMapper.readValue(message, OrderCreatedEvent.class);

            // Cache product information for later use
            inventoryService.cacheOrderProduct(event.orderId(), event.productId());

            acknowledgment.acknowledge();

        } catch (Exception e) {
            log.error("Error processing order event", e);
            acknowledgment.acknowledge(); // Acknowledge anyway since this is just caching
        }
    }

    /**
     * Listen to payment events to reserve inventory
     */
    @KafkaListener(topics = "payment-events", groupId = "inventory-service-group")
    public void handlePaymentEvent(@Payload String message,
                                   @Header(KafkaHeaders.RECEIVED_KEY) String key,
                                   Acknowledgment acknowledgment) {
        try {
            log.debug("Received payment event: {}", message);

            var jsonNode = objectMapper.readTree(message);
            String eventType = jsonNode.get("eventType").asText();

            if ("PaymentProcessedEvent".equals(eventType)) {
                PaymentProcessedEvent event = objectMapper.readValue(message, PaymentProcessedEvent.class);
                handlePaymentProcessed(event);
            }

            acknowledgment.acknowledge();

        } catch (Exception e) {
            log.error("Error processing payment event", e);
            // Don't acknowledge - message will be retried
        }
    }

    private void handlePaymentProcessed(PaymentProcessedEvent event) {
        idempotencyService.executeIdempotently(
                event.eventId(),
                "PaymentProcessedEvent",
                event.orderId(),
                () -> {
                    log.info("Processing inventory reservation for order: {}", event.orderId());

                    // Get product info from cache (stored when OrderCreatedEvent was received)
                    String productId = inventoryService.getProductIdForOrder(event.orderId());

                    if (productId == null) {
                        log.error("Product information not found for order: {}", event.orderId());
                        return;
                    }

                    // For demo purposes, we'll use a default quantity
                    // In a real system, this would also be cached from OrderCreatedEvent
                    Integer quantity = 1; // This should come from cached order data

                    inventoryService.reserveInventory(event, productId, quantity);
                }
        );
    }

}
