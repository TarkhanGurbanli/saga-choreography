package az.tarkhangurbanli.inventory.service.impl;

import az.tarkhangurbanli.inventory.event.InventoryFailedEvent;
import az.tarkhangurbanli.inventory.event.InventoryReservedEvent;
import az.tarkhangurbanli.inventory.event.PaymentProcessedEvent;
import az.tarkhangurbanli.inventory.model.entity.Inventory;
import az.tarkhangurbanli.inventory.model.entity.Reservation;
import az.tarkhangurbanli.inventory.model.enums.ReservationStatus;
import az.tarkhangurbanli.inventory.repository.InventoryRepository;
import az.tarkhangurbanli.inventory.repository.ReservationRepository;
import az.tarkhangurbanli.inventory.service.InventoryService;
import az.tarkhangurbanli.inventory.service.OutboxService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
@RequiredArgsConstructor
public class InventoryServiceImpl implements InventoryService {

    private final InventoryRepository inventoryRepository;
    private final ReservationRepository reservationRepository;
    private final OutboxService outboxService;

    // Cache to store order-product mapping
    private final Map<String, String> orderProductCache = new ConcurrentHashMap<>();

    /**
     * Store order-product mapping from OrderCreatedEvent
     */
    @Override
    public void cacheOrderProduct(String orderId, String productId) {
        orderProductCache.put(orderId, productId);
        log.debug("Cached product {} for order {}", productId, orderId);
    }

    /**
     * Reserve inventory for an order
     */
    @Override
    @Transactional
    public void reserveInventory(PaymentProcessedEvent paymentEvent, String productId, Integer quantity) {
        String reservationId = UUID.randomUUID().toString();

        // Check if reservation already exists
        if (reservationRepository.findByOrderId(paymentEvent.orderId()).isPresent()) {
            log.info("Reservation already exists for order: {}", paymentEvent.orderId());
            return;
        }

        // Get inventory
        Inventory inventory = inventoryRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found: " + productId));

        // Check availability
        if (inventory.getAvailableQuantity() < quantity) {
            handleReservationFailure(paymentEvent.orderId(), productId, quantity,
                    "Insufficient inventory. Available: " + inventory.getAvailableQuantity());
            return;
        }

        // Reserve inventory
        inventory.setAvailableQuantity(inventory.getAvailableQuantity() - quantity);
        inventory.setReservedQuantity(inventory.getReservedQuantity() + quantity);
        inventoryRepository.save(inventory);

        // Create reservation record
        Reservation reservation = Reservation.builder()
                .reservationId(reservationId)
                .orderId(paymentEvent.orderId())
                .productId(productId)
                .quantity(quantity)
                .status(ReservationStatus.RESERVED)
                .build();

        reservationRepository.save(reservation);
        log.info("Reserved {} units of product {} for order {}",
                quantity, productId, paymentEvent.orderId());

        // Publish success event
        handleReservationSuccess(paymentEvent.orderId(), productId, quantity);
    }

    /**
     * Handle successful reservation
     */
    private void handleReservationSuccess(String orderId, String productId, Integer quantity) {
        String eventId = UUID.randomUUID().toString();
        InventoryReservedEvent event = new InventoryReservedEvent(
                eventId,
                orderId,
                productId,
                quantity,
                LocalDateTime.now()
        );

        outboxService.saveToOutbox(event, orderId);
        log.info("Inventory reservation successful for order: {}", orderId);
    }

    /**
     * Handle reservation failure
     */
    private void handleReservationFailure(String orderId, String productId,
                                          Integer quantity, String reason) {
        // Create failed reservation record
        Reservation reservation = Reservation.builder()
                .reservationId(UUID.randomUUID().toString())
                .orderId(orderId)
                .productId(productId)
                .quantity(quantity)
                .status(ReservationStatus.FAILED)
                .build();

        reservationRepository.save(reservation);

        String eventId = UUID.randomUUID().toString();
        InventoryFailedEvent event = new InventoryFailedEvent(
                eventId,
                orderId,
                productId,
                reason,
                LocalDateTime.now()
        );

        outboxService.saveToOutbox(event, orderId);
        log.warn("Inventory reservation failed for order {}: {}", orderId, reason);
    }

    /**
     * Get product ID from cache
     */
    @Override
    public String getProductIdForOrder(String orderId) {
        return orderProductCache.get(orderId);
    }

}
