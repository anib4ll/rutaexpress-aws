package cl.duoc.rutaexpress.shipments.controller;

import cl.duoc.rutaexpress.shipments.dto.CreateShipmentRequest;
import cl.duoc.rutaexpress.shipments.model.Shipment;
import cl.duoc.rutaexpress.shipments.messaging.ShipmentEventPublisher;
import cl.duoc.rutaexpress.shipments.repository.ShipmentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/shipments")
public class ShipmentController {

    private static final List<String> ALLOWED_STATUSES =
            List.of("CREADO", "EN_TRANSITO", "ENTREGADO");

    private final ShipmentRepository shipmentRepository;
    private final ShipmentEventPublisher eventPublisher;

    public ShipmentController(
            ShipmentRepository shipmentRepository,
            ShipmentEventPublisher eventPublisher) {
        this.shipmentRepository = shipmentRepository;
        this.eventPublisher = eventPublisher;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<List<Shipment>> getAllShipments() {
        return ResponseEntity.ok(shipmentRepository.findAll());
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<Shipment> getShipmentById(@PathVariable Long id) {
        return shipmentRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @Transactional
    public ResponseEntity<Shipment> createShipment(
            @Valid @RequestBody CreateShipmentRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        String userEmail = "usuario@rutaexpress.cl";

        if (jwt != null) {
            String preferredUsername =
                    jwt.getClaimAsString("preferred_username");

            if (preferredUsername != null &&
                    !preferredUsername.isBlank()) {
                userEmail = preferredUsername;
            }
        }

        String tracking =
                request.trackingCode() != null &&
                !request.trackingCode().isBlank()
                        ? request.trackingCode()
                        : "RTX-" + UUID.randomUUID()
                                .toString()
                                .substring(0, 8)
                                .toUpperCase();

        String address =
                request.recipientAddress() != null &&
                !request.recipientAddress().isBlank()
                        ? request.recipientAddress()
                        : "Direccion no especificada";

        String description =
                request.description() != null &&
                !request.description().isBlank()
                        ? request.description()
                        : "Sin descripcion";

        Shipment shipment = new Shipment(
                tracking,
                description,
                userEmail,
                address
        );

        if (request.status() != null &&
                !request.status().isBlank()) {
            shipment.setStatus(request.status().toUpperCase());
        }

        Shipment saved = shipmentRepository.save(shipment);
        eventPublisher.publishCreated(saved);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(saved);
    }

    @PatchMapping("/{id}/status")
    @Transactional
    public ResponseEntity<?> updateShipmentStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {

        String newStatus = body.get("status");

        if (newStatus == null || newStatus.isBlank()) {
            return ResponseEntity.badRequest().body(
                    Map.of(
                            "error",
                            "El campo 'status' es obligatorio."
                    )
            );
        }

        newStatus = newStatus.toUpperCase();
        if (!ALLOWED_STATUSES.contains(newStatus)) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", "Estado no permitido. Use CREADO, EN_TRANSITO o ENTREGADO.")
            );
        }

        final String validatedStatus = newStatus;

        return shipmentRepository.findById(id)
                .map(shipment -> {
                    String previousStatus = shipment.getStatus();
                    shipment.setStatus(validatedStatus);
                    Shipment updated =
                            shipmentRepository.save(shipment);
                    eventPublisher.publishStatusChanged(updated, previousStatus);

                    return ResponseEntity.ok(updated);
                })
                .orElse(ResponseEntity.notFound().build());
    }
}
