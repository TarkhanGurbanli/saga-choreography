package az.tarkhangurbanli.order.kafka.listener;

import az.tarkhangurbanli.order.event.InventoryFailedEvent;
import az.tarkhangurbanli.order.event.InventoryReservedEvent;
import az.tarkhangurbanli.order.event.PaymentFailedEvent;
import az.tarkhangurbanli.order.event.PaymentProcessedEvent;
import az.tarkhangurbanli.order.model.enums.OrderStatus;
import az.tarkhangurbanli.order.service.IdempotencyService;
import az.tarkhangurbanli.order.service.OrderService;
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

    private final OrderService orderService;
    private final IdempotencyService idempotencyService;
    private final ObjectMapper objectMapper;

    /**
     * Listen to payment events
     */
    @KafkaListener(topics = "payment-events", groupId = "order-service-group")
    public void handlePaymentEvent(@Payload String message,
                                   @Header(KafkaHeaders.RECEIVED_KEY) String key,
                                   Acknowledgment acknowledgment) {
        try {
            log.info("Received payment event: {}", message);

            // Deserialize to determine event type
            var jsonNode = objectMapper.readTree(message);
            var eventType = jsonNode.get("eventType").asText();

            if ("PaymentProcessedEvent".equals(eventType)) {
                PaymentProcessedEvent event = objectMapper.readValue(message, PaymentProcessedEvent.class);
                handlePaymentProcessed(event);
            } else if ("PaymentFailedEvent".equals(eventType)) {
                PaymentFailedEvent event = objectMapper.readValue(message, PaymentFailedEvent.class);
                handlePaymentFailed(event);
            }

            acknowledgment.acknowledge();
        } catch (Exception e) {
            log.error("Error processing payment event", e);
            // Don't acknowledge - message will be retried
        }
    }

    /**
     * Listen to inventory events
     */
    @KafkaListener(topics = "inventory-events", groupId = "order-service-group")
    public void handleInventoryEvent(@Payload String message,
                                     @Header(KafkaHeaders.RECEIVED_KEY) String key,
                                     Acknowledgment acknowledgment) {
        try {
            log.debug("Received inventory event: {}", message);

            var jsonNode = objectMapper.readTree(message);
            String eventType = jsonNode.get("eventType").asText();

            if ("InventoryReservedEvent".equals(eventType)) {
                InventoryReservedEvent event = objectMapper.readValue(message, InventoryReservedEvent.class);
                handleInventoryReserved(event);
            } else if ("InventoryFailedEvent".equals(eventType)) {
                InventoryFailedEvent event = objectMapper.readValue(message, InventoryFailedEvent.class);
                handleInventoryFailed(event);
            }

            acknowledgment.acknowledge();

        } catch (Exception e) {
            log.error("Error processing inventory event", e);
            // Don't acknowledge - message will be retried
        }
    }

    private void handlePaymentProcessed(PaymentProcessedEvent event) {
        idempotencyService.executeIdempotently(
                event.eventId(),
                "PaymentProcessedEvent",
                event.orderId(),
                () -> {
                    log.info("Payment processed for order: {}", event.orderId());
                    orderService.updateOrderStatus(
                            event.orderId(),
                            OrderStatus.PAYMENT_COMPLETED,
                            null
                    );
                }
        );
    }

    private void handlePaymentFailed(PaymentFailedEvent event) {
        idempotencyService.executeIdempotently(
                event.eventId(),
                "PaymentFailedEvent",
                event.orderId(),
                () -> {
                    log.warn("Payment failed for order: {}, reason: {}",
                            event.orderId(), event.reason());
                    orderService.updateOrderStatus(
                            event.orderId(),
                            OrderStatus.PAYMENT_FAILED,
                            event.reason()
                    );
                }
        );
    }

    private void handleInventoryReserved(InventoryReservedEvent event) {
        idempotencyService.executeIdempotently(
                event.eventId(),
                "InventoryReservedEvent",
                event.orderId(),
                () -> {
                    log.info("Inventory reserved for order: {}", event.orderId());
                    orderService.updateOrderStatus(
                            event.orderId(),
                            OrderStatus.COMPLETED,
                            null
                    );
                }
        );
    }

    private void handleInventoryFailed(InventoryFailedEvent event) {
        idempotencyService.executeIdempotently(
                event.eventId(),
                "InventoryFailedEvent",
                event.orderId(),
                () -> {
                    log.warn("Inventory reservation failed for order: {}, reason: {}",
                            event.orderId(), event.reason());
                    orderService.updateOrderStatus(
                            event.orderId(),
                            OrderStatus.INVENTORY_FAILED,
                            event.reason()
                    );
                }
        );
    }


}
