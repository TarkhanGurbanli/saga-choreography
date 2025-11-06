package az.tarkhangurbanli.order.repository;

import az.tarkhangurbanli.order.model.entity.ProcessedEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, Long> {

    boolean existsByEventId(String eventId);

    Optional<ProcessedEvent> findByEventId(String eventId);

    @Query("SELECT p FROM ProcessedEvent p WHERE p.processedAt < :threshold")
    List<ProcessedEvent> findProcessedEventsBefore(LocalDateTime threshold);

}
