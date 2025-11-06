package az.tarkhangurbanli.paymentservice.service;

import az.tarkhangurbanli.paymentservice.event.OrderCreatedEvent;

public interface PaymentService {

    void processPayment(OrderCreatedEvent orderEvent);

}
