package az.tarkhangurbanli.order.service.impl;

import az.tarkhangurbanli.order.event.OrderCreatedEvent;
import az.tarkhangurbanli.order.model.dto.request.CreateOrderRequest;
import az.tarkhangurbanli.order.model.dto.response.OrderResponse;
import az.tarkhangurbanli.order.model.entity.Order;
import az.tarkhangurbanli.order.model.enums.OrderStatus;
import az.tarkhangurbanli.order.repository.OrderRepository;
import az.tarkhangurbanli.order.service.OrderService;
import az.tarkhangurbanli.order.service.OutboxService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final OutboxService outboxService;

    /**
     * Create a new order
     */
    @Override
    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        String orderId = UUID.randomUUID().toString();
        String eventId = UUID.randomUUID().toString();

        Order order = Order.builder()
                .orderId(orderId)
                .customerId(request.customerId())
                .productId(request.productId())
                .quantity(request.quantity())
                .amount(request.amount())
                .status(OrderStatus.PENDING)
                .build();

        Order savedOrder = orderRepository.save(order);
        log.info("Created order: {}", orderId);

        OrderCreatedEvent event = new OrderCreatedEvent(
                eventId,
                orderId,
                request.customerId(),
                request.productId(),
                request.quantity(),
                request.amount(),
                LocalDateTime.now()
        );

        outboxService.saveToOutbox(event);

        return mapToResponse(savedOrder);
    }

    /**
     * Update order status
     */
    @Override
    @Transactional
    public void updateOrderStatus(String orderId, OrderStatus status, String failureReason) {
        orderRepository.findById(orderId).ifPresent(order -> {
            order.setStatus(status);
            if (failureReason != null) {
                order.setFailureReason(failureReason);
            }
            orderRepository.save(order);
            log.info("Updated order {} status to {}", orderId, status);
        });
    }

    /**
     * Get order by ID
     */
    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrder(String orderId) {
        return orderRepository.findById(orderId)
                .map(this::mapToResponse)
                .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));
    }

    /**
     * Get all orders for a customer
     */
    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getCustomerOrders(String customerId) {
        return List.of();
    }

    private OrderResponse mapToResponse(Order order) {
        return new OrderResponse(
                order.getOrderId(),
                order.getCustomerId(),
                order.getProductId(),
                order.getQuantity(),
                order.getAmount(),
                order.getStatus(),
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }

}
