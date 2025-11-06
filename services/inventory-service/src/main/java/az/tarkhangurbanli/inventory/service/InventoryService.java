package az.tarkhangurbanli.inventory.service;

import az.tarkhangurbanli.inventory.event.PaymentProcessedEvent;

public interface InventoryService {

    void cacheOrderProduct(String orderId, String productId);

    void reserveInventory(PaymentProcessedEvent paymentEvent, String productId, Integer quantity);

    String getProductIdForOrder(String orderId);

}
