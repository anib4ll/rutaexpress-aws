package cl.duoc.rutaexpress.shipments.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CreateShipmentRequest(
    String description,
    String recipientAddress,
    String trackingCode,
    String status
) {}