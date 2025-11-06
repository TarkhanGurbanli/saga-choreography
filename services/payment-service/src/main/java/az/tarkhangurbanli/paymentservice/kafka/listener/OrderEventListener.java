package az.tarkhangurbanli.paymentservice.kafka.listener;

import az.tarkhangurbanli.paymentservice.event.OrderCreatedEvent;
import az.tarkhangurbanli.paymentservice.service.IdempotencyService;
import az.tarkhangurbanli.paymentservice.service.PaymentService;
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
public class OrderEventListener {

    private final PaymentService paymentService;
    private final IdempotencyService idempotencyService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "order-events", groupId = "payment-service-group")
    public void handleOrderEvent(@Payload String message,
                                 @Header(KafkaHeaders.RECEIVED_KEY) String key,
                                 Acknowledgment acknowledgment) {
        try {
            log.debug("Received order event: {}", message);

            // Deserialize message
            OrderCreatedEvent event = objectMapper.readValue(message, OrderCreatedEvent.class);

            // Process with idempotency
            idempotencyService.executeIdempotently(
                    event.eventId(),
                    "OrderCreatedEvent",
                    event.orderId(),
                    () -> {
                        log.info("Processing payment for order: {}", event.orderId());
                        paymentService.processPayment(event);
                    }
            );

            acknowledgment.acknowledge();

        } catch (Exception e) {
            log.error("Error processing order event", e);
            // Don't acknowledge - message will be retried
        }
    }

}
