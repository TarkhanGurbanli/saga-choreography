package az.tarkhangurbanli.notification.kafka;

import az.tarkhangurbanli.notification.model.enums.NotificationType;
import az.tarkhangurbanli.notification.service.NotificationService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class SagaEventListener {

    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = {"order-events", "payment-events", "inventory-events"},
            groupId = "notification-service-group")
    public void handleSagaEvents(@Payload String message, Acknowledgment acknowledgment) {
        try {
            JsonNode jsonNode = objectMapper.readTree(message);
            String eventType = jsonNode.has("eventType") ?
                    jsonNode.get("eventType").asText() :
                    determineEventType(jsonNode);

            String eventId = jsonNode.get("eventId").asText();
            String orderId = jsonNode.get("orderId").asText();
            String customerId = jsonNode.has("customerId") ?
                    jsonNode.get("customerId").asText() : "unknown";

            processEvent(eventId, eventType, orderId, customerId, jsonNode);
            acknowledgment.acknowledge();

        } catch (Exception e) {
            log.error("Error processing saga event", e);
            acknowledgment.acknowledge(); // Acknowledge to avoid blocking
        }
    }

    private void processEvent(String eventId, String eventType, String orderId,
                              String customerId, JsonNode jsonNode) {
        notificationService.executeIdempotently(eventId, eventType, () -> {
            switch (eventType) {
                case "OrderCreatedEvent" -> notificationService.sendNotification(
                        orderId, customerId, NotificationType.ORDER_CREATED,
                        String.format("Your order %s has been created and is being processed", orderId)
                );
                case "PaymentProcessedEvent" -> notificationService.sendNotification(
                        orderId, customerId, NotificationType.PAYMENT_PROCESSED,
                        String.format("Payment for order %s has been successfully processed", orderId)
                );
                case "PaymentFailedEvent" -> {
                    String reason = jsonNode.get("reason").asText();
                    notificationService.sendNotification(
                            orderId, customerId, NotificationType.PAYMENT_FAILED,
                            String.format("Payment for order %s failed: %s", orderId, reason)
                    );
                }
                case "InventoryReservedEvent" -> notificationService.sendNotification(
                        orderId, customerId, NotificationType.ORDER_COMPLETED,
                        String.format("Order %s has been completed successfully! Your items are reserved.", orderId)
                );
                case "InventoryFailedEvent" -> {
                    String reason = jsonNode.get("reason").asText();
                    notificationService.sendNotification(
                            orderId, customerId, NotificationType.ORDER_FAILED,
                            String.format("Order %s failed: %s", orderId, reason)
                    );
                }
                default -> log.debug("Unknown event type: {}", eventType);
            }
        });
    }

    private String determineEventType(JsonNode jsonNode) {
        // Fallback logic to determine event type if not explicitly provided
        if (jsonNode.has("paymentId")) {
            return jsonNode.has("reason") ? "PaymentFailedEvent" : "PaymentProcessedEvent";
        } else if (jsonNode.has("productId") && jsonNode.has("quantity")) {
            return jsonNode.has("reason") ? "InventoryFailedEvent" : "InventoryReservedEvent";
        }
        return "OrderCreatedEvent";
    }

}
