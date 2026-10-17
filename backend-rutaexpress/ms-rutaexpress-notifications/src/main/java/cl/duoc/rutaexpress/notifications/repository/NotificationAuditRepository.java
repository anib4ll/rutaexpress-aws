package cl.duoc.rutaexpress.notifications.repository;

import cl.duoc.rutaexpress.notifications.model.NotificationAudit;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface NotificationAuditRepository extends JpaRepository<NotificationAudit, Long> {
    boolean existsByEventId(UUID eventId);
}
