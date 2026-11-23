package cl.duoc.rutaexpress.shipments.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.math.BigDecimal;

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

    @Column(name = "RECIPIENT_NAME", length = 120)
    private String recipientName;

    @Column(name = "RECIPIENT_PHONE", length = 30)
    private String recipientPhone;

    @Column(name = "RECIPIENT_EMAIL", length = 150)
    private String recipientEmail;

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

    @Column(name = "PACKAGE_TYPE", length = 30)
    private String packageType;

    @Column(name = "WEIGHT_KG", precision = 8, scale = 2)
    private BigDecimal weightKg;

    @Column(name = "SERVICE_TYPE", length = 20)
    private String serviceType;

    @Column(name = "ASSIGNED_VEHICLE", length = 30)
    private String assignedVehicle;

    @Column(name = "SUBTOTAL", precision = 12, scale = 0)
    private BigDecimal subtotal;

    @Column(name = "TAX_AMOUNT", precision = 12, scale = 0)
    private BigDecimal taxAmount;

    @Column(name = "TOTAL_PRICE", precision = 12, scale = 0)
    private BigDecimal totalPrice;

    @Column(name = "ASSIGNED_COURIER_EMAIL", length = 150)
    private String assignedCourierEmail;

    @Column(name = "COURIER_ASSIGNED_AT")
    private LocalDateTime courierAssignedAt;

    @Column(name = "DELIVERED_AT")
    private LocalDateTime deliveredAt;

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

    public String getRecipientName() { return recipientName; }
    public void setRecipientName(String recipientName) { this.recipientName = recipientName; }

    public String getRecipientPhone() { return recipientPhone; }
    public void setRecipientPhone(String recipientPhone) { this.recipientPhone = recipientPhone; }

    public String getRecipientEmail() { return recipientEmail; }
    public void setRecipientEmail(String recipientEmail) { this.recipientEmail = recipientEmail; }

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

    public String getPackageType() { return packageType; }
    public void setPackageType(String packageType) { this.packageType = packageType; }

    public BigDecimal getWeightKg() { return weightKg; }
    public void setWeightKg(BigDecimal weightKg) { this.weightKg = weightKg; }

    public String getServiceType() { return serviceType; }
    public void setServiceType(String serviceType) { this.serviceType = serviceType; }

    public String getAssignedVehicle() { return assignedVehicle; }
    public void setAssignedVehicle(String assignedVehicle) { this.assignedVehicle = assignedVehicle; }

    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }

    public BigDecimal getTaxAmount() { return taxAmount; }
    public void setTaxAmount(BigDecimal taxAmount) { this.taxAmount = taxAmount; }

    public BigDecimal getTotalPrice() { return totalPrice; }
    public void setTotalPrice(BigDecimal totalPrice) { this.totalPrice = totalPrice; }

    public String getAssignedCourierEmail() { return assignedCourierEmail; }
    public void setAssignedCourierEmail(String assignedCourierEmail) { this.assignedCourierEmail = assignedCourierEmail; }

    public LocalDateTime getCourierAssignedAt() { return courierAssignedAt; }
    public void setCourierAssignedAt(LocalDateTime courierAssignedAt) { this.courierAssignedAt = courierAssignedAt; }

    public LocalDateTime getDeliveredAt() { return deliveredAt; }
    public void setDeliveredAt(LocalDateTime deliveredAt) { this.deliveredAt = deliveredAt; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
