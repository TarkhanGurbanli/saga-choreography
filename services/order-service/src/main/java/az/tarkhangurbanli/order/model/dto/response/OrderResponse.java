package az.tarkhangurbanli.order.model.dto.response;

import az.tarkhangurbanli.order.model.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrderResponse(
        String orderId,
        String customerId,
        String productId,
        Integer quantity,
        BigDecimal amount,
        OrderStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
