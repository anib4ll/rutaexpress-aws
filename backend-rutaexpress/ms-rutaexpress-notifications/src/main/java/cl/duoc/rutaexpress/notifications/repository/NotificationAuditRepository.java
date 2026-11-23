package cl.duoc.rutaexpress.notifications.repository;

import cl.duoc.rutaexpress.notifications.model.NotificationAudit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.UUID;

public interface NotificationAuditRepository extends JpaRepository<NotificationAudit, Long> {
    boolean existsByEventId(UUID eventId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            INSERT INTO notification_audit (
                event_id,
                event_type,
                shipment_id,
                tracking_code,
                previous_status,
                current_status,
                recipient_email,
                event_occurred_at,
                processed_at,
                delivery_status
            ) VALUES (
                :eventId,
                :eventType,
                :shipmentId,
                :trackingCode,
                :previousStatus,
                :currentStatus,
                :recipientEmail,
                :eventOccurredAt,
                CURRENT_TIMESTAMP,
                'SIMULATED_SENT'
            )
            ON CONFLICT (event_id) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(
            @Param("eventId") UUID eventId,
            @Param("eventType") String eventType,
            @Param("shipmentId") Long shipmentId,
            @Param("trackingCode") String trackingCode,
            @Param("previousStatus") String previousStatus,
            @Param("currentStatus") String currentStatus,
            @Param("recipientEmail") String recipientEmail,
            @Param("eventOccurredAt") Instant eventOccurredAt);
}
