package az.tarkhangurbanli.paymentservice.repository;

import az.tarkhangurbanli.paymentservice.model.outbox.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, String> {

    @Query("SELECT o FROM OutboxEvent o WHERE o.processed = false ORDER BY o.createdAt ASC")
    List<OutboxEvent> findUnprocessedEvents();

    @Query("SELECT o FROM OutboxEvent o WHERE o.processed = true AND o.processedAt < :threshold")
    List<OutboxEvent> findProcessedEventsBefore(LocalDateTime threshold);

}
