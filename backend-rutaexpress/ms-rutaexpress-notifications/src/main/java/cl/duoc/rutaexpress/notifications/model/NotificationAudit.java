package cl.duoc.rutaexpress.notifications.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "NOTIFICATION_AUDIT", uniqueConstraints =
        @UniqueConstraint(name = "UK_NOTIFICATION_EVENT", columnNames = "EVENT_ID"))
public class NotificationAudit {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "EVENT_ID", nullable = false)
    private UUID eventId;

    @Column(name = "EVENT_TYPE", nullable = false, length = 60)
    private String eventType;

    @Column(name = "SHIPMENT_ID", nullable = false)
    private Long shipmentId;

    @Column(name = "TRACKING_CODE", nullable = false, length = 50)
    private String trackingCode;

    @Column(name = "PREVIOUS_STATUS", length = 30)
    private String previousStatus;

    @Column(name = "CURRENT_STATUS", nullable = false, length = 30)
    private String currentStatus;

    @Column(name = "RECIPIENT_EMAIL", nullable = false, length = 120)
    private String recipientEmail;

    @Column(name = "EVENT_OCCURRED_AT", nullable = false)
    private Instant eventOccurredAt;

    @Column(name = "PROCESSED_AT", nullable = false)
    private Instant processedAt;

    @Column(name = "DELIVERY_STATUS", nullable = false, length = 30)
    private String deliveryStatus;

    protected NotificationAudit() { }

    public NotificationAudit(UUID eventId, String eventType, Long shipmentId, String trackingCode,
                             String previousStatus, String currentStatus, String recipientEmail,
                             Instant eventOccurredAt) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.shipmentId = shipmentId;
        this.trackingCode = trackingCode;
        this.previousStatus = previousStatus;
        this.currentStatus = currentStatus;
        this.recipientEmail = recipientEmail;
        this.eventOccurredAt = eventOccurredAt;
        this.processedAt = Instant.now();
        this.deliveryStatus = "SIMULATED_SENT";
    }
}
