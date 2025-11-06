package az.tarkhangurbanli.order.service;

import az.tarkhangurbanli.order.model.dto.request.CreateOrderRequest;
import az.tarkhangurbanli.order.model.dto.response.OrderResponse;
import az.tarkhangurbanli.order.model.enums.OrderStatus;

import java.util.List;

public interface OrderService {

    OrderResponse createOrder(CreateOrderRequest request);

    void updateOrderStatus(String orderId, OrderStatus status, String failureReason);

    OrderResponse getOrder(String orderId);

    List<OrderResponse> getCustomerOrders(String customerId);

}
