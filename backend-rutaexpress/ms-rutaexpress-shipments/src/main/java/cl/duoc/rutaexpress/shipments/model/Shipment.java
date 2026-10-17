package cl.duoc.rutaexpress.shipments.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "SHIPMENTS")
public class Shipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "TRACKING_CODE", unique = true, nullable = false, length = 50)
    private String trackingCode;

    @Column(name = "STATUS", nullable = false, length = 30)
    private String status; // CREADO, ACEPTADO, EN_BODEGA, EN_RUTA, ENTREGADO, CANCELADO

    @Column(name = "DESCRIPTION", length = 255)
    private String description;

    @Column(name = "SENDER_EMAIL", length = 100)
    private String senderEmail;

    @Column(name = "RECIPIENT_ADDRESS", nullable = false, length = 200)
    private String recipientAddress;

    @Column(name = "DESTINATION_COUNTRY", length = 60)
    private String destinationCountry;

    @Column(name = "DESTINATION_REGION", length = 100)
    private String destinationRegion;

    @Column(name = "DESTINATION_COMMUNE", length = 100)
    private String destinationCommune;

    @Column(name = "DESTINATION_LATITUDE")
    private Double destinationLatitude;

    @Column(name = "DESTINATION_LONGITUDE")
    private Double destinationLongitude;

    @Column(name = "ADDRESS_VALIDATED")
    private Boolean addressValidated = false;

    @Column(name = "CREATED_AT", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
        if (this.status == null) {
            this.status = "CREADO";
        }
    }

    public Shipment() {}

    public Shipment(String trackingCode, String description, String senderEmail, String recipientAddress) {
        this.trackingCode = trackingCode;
        this.description = description;
        this.senderEmail = senderEmail;
        this.recipientAddress = recipientAddress;
    }

    // Getters y Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTrackingCode() { return trackingCode; }
    public void setTrackingCode(String trackingCode) { this.trackingCode = trackingCode; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getSenderEmail() { return senderEmail; }
    public void setSenderEmail(String senderEmail) { this.senderEmail = senderEmail; }

    public String getRecipientAddress() { return recipientAddress; }
    public void setRecipientAddress(String recipientAddress) { this.recipientAddress = recipientAddress; }

    public String getDestinationCountry() { return destinationCountry; }
    public void setDestinationCountry(String destinationCountry) { this.destinationCountry = destinationCountry; }

    public String getDestinationRegion() { return destinationRegion; }
    public void setDestinationRegion(String destinationRegion) { this.destinationRegion = destinationRegion; }

    public String getDestinationCommune() { return destinationCommune; }
    public void setDestinationCommune(String destinationCommune) { this.destinationCommune = destinationCommune; }

    public Double getDestinationLatitude() { return destinationLatitude; }
    public void setDestinationLatitude(Double destinationLatitude) { this.destinationLatitude = destinationLatitude; }

    public Double getDestinationLongitude() { return destinationLongitude; }
    public void setDestinationLongitude(Double destinationLongitude) { this.destinationLongitude = destinationLongitude; }

    public Boolean getAddressValidated() { return addressValidated; }
    public void setAddressValidated(Boolean addressValidated) { this.addressValidated = addressValidated; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
