package az.tarkhangurbanli.paymentservice.service.impl;

import az.tarkhangurbanli.paymentservice.event.OrderCreatedEvent;
import az.tarkhangurbanli.paymentservice.event.PaymentFailedEvent;
import az.tarkhangurbanli.paymentservice.event.PaymentProcessedEvent;
import az.tarkhangurbanli.paymentservice.model.entity.Payment;
import az.tarkhangurbanli.paymentservice.model.enums.PaymentStatus;
import az.tarkhangurbanli.paymentservice.repository.PaymentRepository;
import az.tarkhangurbanli.paymentservice.service.OutboxService;
import az.tarkhangurbanli.paymentservice.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Random;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final OutboxService outboxService;
    private final Random random = new Random();

    @Value("${payment.retry.max-attempts}")
    private int maxRetryAttempts;

    /**
     * Process payment for an order
     */
    @Override
    @Transactional
    public void processPayment(OrderCreatedEvent orderEvent) {
        String paymentId = UUID.randomUUID().toString();

        if (paymentRepository.findByOrderId(orderEvent.orderId()).isPresent()) {
            log.info("Payment already exists for order: {}", orderEvent.orderId());
            return;
        }

        Payment payment = Payment.builder()
                .paymentId(paymentId)
                .orderId(orderEvent.orderId())
                .customerId(orderEvent.customerId())
                .amount(orderEvent.amount())
                .status(PaymentStatus.PROCESSING)
                .retryCount(0)
                .build();

        paymentRepository.save(payment);
        log.info("Processing payment {} for order {}", paymentId, orderEvent.orderId());

        boolean success = attemptPayment(payment);

        if (success) {
            handlePaymentSuccess(payment);
        } else {
            handlePaymentFailure(payment, "Payment processing failed after retries");
        }
    }

    /**
     * Attempt payment with retry logic
     */
    private boolean attemptPayment(Payment payment) {
        for (int attempt = 0; attempt < maxRetryAttempts; attempt++) {
            try {
                // Simulate payment gateway call
                // 80% success rate
                boolean success = random.nextInt(100) < 80;

                if (success) {
                    log.info("Payment {} successful on attempt {}",
                            payment.getPaymentId(), attempt + 1);
                    return true;
                }

                log.warn("Payment {} failed on attempt {}",
                        payment.getPaymentId(), attempt + 1);

                payment.setRetryCount(attempt + 1);
                paymentRepository.save(payment);

                // Exponential backoff
                if (attempt < maxRetryAttempts - 1) {
                    Thread.sleep(2000L * (attempt + 1));
                }

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("Payment retry interrupted", e);
                return false;
            }
        }

        return false;
    }

    /**
     * Handle successful payment
     */
    private void handlePaymentSuccess(Payment payment) {
        payment.setStatus(PaymentStatus.COMPLETED);
        paymentRepository.save(payment);

        String eventId = UUID.randomUUID().toString();
        PaymentProcessedEvent event = new PaymentProcessedEvent(
                eventId,
                payment.getOrderId(),
                payment.getPaymentId(),
                payment.getAmount(),
                LocalDateTime.now()
        );

        outboxService.saveToOutbox(event, payment.getOrderId());
        log.info("Payment {} completed successfully", payment.getPaymentId());
    }

    /**
     * Handle payment failure
     */
    private void handlePaymentFailure(Payment payment, String reason) {
        payment.setStatus(PaymentStatus.FAILED);
        payment.setFailureReason(reason);
        paymentRepository.save(payment);

        String eventId = UUID.randomUUID().toString();
        PaymentFailedEvent event = new PaymentFailedEvent(
                eventId,
                payment.getOrderId(),
                reason,
                LocalDateTime.now()
        );

        outboxService.saveToOutbox(event, payment.getOrderId());
        log.error("Payment {} failed: {}", payment.getPaymentId(), reason);
    }

}
