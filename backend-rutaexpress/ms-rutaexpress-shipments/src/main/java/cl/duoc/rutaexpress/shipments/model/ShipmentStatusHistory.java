package cl.duoc.rutaexpress.shipments.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "SHIPMENT_STATUS_HISTORY")
public class ShipmentStatusHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "SHIPMENT_ID", nullable = false)
    private Long shipmentId;

    @Column(name = "TRACKING_CODE", nullable = false, length = 50)
    private String trackingCode;

    @Column(name = "PREVIOUS_STATUS", length = 30)
    private String previousStatus;

    @Column(name = "CURRENT_STATUS", nullable = false, length = 30)
    private String currentStatus;

    @Column(name = "CHANGED_BY", nullable = false, length = 120)
    private String changedBy;

    @Column(name = "CHANGED_AT", nullable = false)
    private LocalDateTime changedAt;

    protected ShipmentStatusHistory() { }

    public ShipmentStatusHistory(Long shipmentId, String trackingCode, String previousStatus,
                                 String currentStatus, String changedBy) {
        this.shipmentId = shipmentId;
        this.trackingCode = trackingCode;
        this.previousStatus = previousStatus;
        this.currentStatus = currentStatus;
        this.changedBy = changedBy;
        this.changedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getShipmentId() { return shipmentId; }
    public String getTrackingCode() { return trackingCode; }
    public String getPreviousStatus() { return previousStatus; }
    public String getCurrentStatus() { return currentStatus; }
    public String getChangedBy() { return changedBy; }
    public LocalDateTime getChangedAt() { return changedAt; }
}
