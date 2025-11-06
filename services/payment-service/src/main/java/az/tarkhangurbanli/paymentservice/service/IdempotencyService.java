package az.tarkhangurbanli.paymentservice.service;

public interface IdempotencyService {

    boolean isEventProcessed(String eventId);

    void markEventAsProcessed(String eventId, String eventType, String aggregateId);

    boolean executeIdempotently(String eventId, String eventType,
                                String aggregateId, Runnable action);

}
