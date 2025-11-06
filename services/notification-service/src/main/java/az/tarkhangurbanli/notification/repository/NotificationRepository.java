package az.tarkhangurbanli.notification.repository;

import az.tarkhangurbanli.notification.model.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
}
