package cl.duoc.rutaexpress.shipments.controller;

import cl.duoc.rutaexpress.shipments.dto.CreateShipmentRequest;
import cl.duoc.rutaexpress.shipments.dto.AddressValidationRequest;
import cl.duoc.rutaexpress.shipments.dto.AddressValidationResult;
import cl.duoc.rutaexpress.shipments.dto.AssignCourierRequest;
import cl.duoc.rutaexpress.shipments.model.Shipment;
import cl.duoc.rutaexpress.shipments.model.ShipmentStatusHistory;
import cl.duoc.rutaexpress.shipments.messaging.ShipmentEventPublisher;
import cl.duoc.rutaexpress.shipments.repository.ShipmentRepository;
import cl.duoc.rutaexpress.shipments.repository.ShipmentStatusHistoryRepository;
import cl.duoc.rutaexpress.shipments.service.GeoapifyAddressService;
import cl.duoc.rutaexpress.shipments.service.ShippingPriceService;
import cl.duoc.rutaexpress.shipments.service.ShippingPriceService.ShippingPrice;
import cl.duoc.rutaexpress.shipments.service.ShipmentDashboardService;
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
import java.time.LocalDateTime;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

@RestController
@RequestMapping("/api/shipments")
public class ShipmentController {

    private final ShipmentRepository shipmentRepository;
    private final ShipmentStatusHistoryRepository historyRepository;
    private final ShipmentEventPublisher eventPublisher;
    private final GeoapifyAddressService addressService;
    private final ShippingPriceService priceService;
    private final ShipmentDashboardService dashboardService;

    public ShipmentController(
            ShipmentRepository shipmentRepository,
            ShipmentStatusHistoryRepository historyRepository,
            ShipmentEventPublisher eventPublisher,
            GeoapifyAddressService addressService,
            ShippingPriceService priceService,
            ShipmentDashboardService dashboardService) {
        this.shipmentRepository = shipmentRepository;
        this.historyRepository = historyRepository;
        this.eventPublisher = eventPublisher;
        this.addressService = addressService;
        this.priceService = priceService;
        this.dashboardService = dashboardService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<?> getDashboard(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {

        if (from != null && to != null && to.isBefore(from)) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "La fecha final no puede ser anterior a la fecha inicial"
            ));
        }
        return ResponseEntity.ok(dashboardService.buildDashboard(from, to));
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
    public ResponseEntity<?> createShipment(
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

        AddressValidationResult addressResult = addressService.validate(request.address());
        if (!addressResult.valid()) {
            return ResponseEntity.unprocessableEntity().body(Map.of(
                    "error", "Direccion no valida",
                    "detail", addressResult.message()
            ));
        }

        String description =
                request.description() != null &&
                !request.description().isBlank()
                        ? request.description()
                        : "Sin descripcion";

        Shipment shipment = new Shipment(
                tracking,
                description,
                userEmail,
                addressResult.formattedAddress()
        );

        shipment.setRecipientName(request.recipientName().trim());
        shipment.setRecipientPhone(request.recipientPhone().replaceAll("\\s+", " ").trim());
        shipment.setRecipientEmail(request.recipientEmail().trim().toLowerCase());

        shipment.setDestinationCountry(request.country());
        shipment.setDestinationRegion(request.region());
        shipment.setDestinationCommune(request.commune());
        shipment.setDestinationLatitude(addressResult.latitude());
        shipment.setDestinationLongitude(addressResult.longitude());
        shipment.setAddressValidated(true);

        ShippingPrice price = priceService.calculate(
                request.packageType(), request.weightKg(), request.serviceType());
        shipment.setPackageType(request.packageType());
        shipment.setWeightKg(request.weightKg());
        shipment.setServiceType(request.serviceType());
        shipment.setAssignedVehicle(price.assignedVehicle());
        shipment.setSubtotal(price.subtotal());
        shipment.setTaxAmount(price.tax());
        shipment.setTotalPrice(price.total());

        if (request.status() != null &&
                !request.status().isBlank()) {
            shipment.setStatus(request.status().toUpperCase());
        }

        Shipment saved = shipmentRepository.save(shipment);
        historyRepository.save(new ShipmentStatusHistory(
                saved.getId(), saved.getTrackingCode(), null, saved.getStatus(), userEmail));
        eventPublisher.publishCreated(saved);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(saved);
    }

    @PostMapping("/validate-address")
    public ResponseEntity<AddressValidationResult> validateAddress(
            @Valid @RequestBody AddressValidationRequest request) {
        AddressValidationResult result = addressService.validate(request);
        return ResponseEntity.status(result.valid() ? HttpStatus.OK : HttpStatus.UNPROCESSABLE_ENTITY)
                .body(result);
    }

    @GetMapping("/{id}/history")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getStatusHistory(@PathVariable Long id) {
        if (!shipmentRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(historyRepository.findByShipmentIdOrderByChangedAtAsc(id));
    }

    @PatchMapping("/{id}/courier")
    @Transactional
    public ResponseEntity<?> assignCourier(
            @PathVariable Long id,
            @Valid @RequestBody AssignCourierRequest request) {

        Shipment shipment = shipmentRepository.findById(id).orElse(null);
        if (shipment == null) {
            return ResponseEntity.notFound().build();
        }
        if (!"CREADO".equals(shipment.getStatus())) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                    "error", "El repartidor solo puede asignarse mientras el envio esta en bodega"
            ));
        }

        shipment.setAssignedCourierEmail(request.courierEmail().trim().toLowerCase());
        shipment.setCourierAssignedAt(LocalDateTime.now());
        return ResponseEntity.ok(shipmentRepository.save(shipment));
    }

    @GetMapping("/deliveries/me")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getMyDeliveries(@AuthenticationPrincipal Jwt jwt) {
        String courierEmail = principalEmail(jwt);
        if (courierEmail == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                    "error", "El token no contiene un correo de usuario"
            ));
        }
        return ResponseEntity.ok(
                shipmentRepository.findByAssignedCourierEmailIgnoreCaseOrderByCreatedAtDesc(courierEmail));
    }

    @PatchMapping("/deliveries/{id}/status")
    @Transactional
    public ResponseEntity<?> updateMyDeliveryStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal Jwt jwt) {

        String courierEmail = principalEmail(jwt);
        if (courierEmail == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                    "error", "El token no contiene un correo de usuario"
            ));
        }

        Shipment shipment = shipmentRepository.findById(id).orElse(null);
        if (shipment == null) {
            return ResponseEntity.notFound().build();
        }
        if (shipment.getAssignedCourierEmail() == null ||
                !shipment.getAssignedCourierEmail().equalsIgnoreCase(courierEmail)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                    "error", "La encomienda no esta asignada al repartidor autenticado"
            ));
        }

        return advanceStatus(shipment, body.get("status"), courierEmail);
    }

    @PatchMapping("/{id}/status")
    @Transactional
    public ResponseEntity<?> updateShipmentStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal Jwt jwt) {

        Shipment shipment = shipmentRepository.findById(id).orElse(null);
        if (shipment == null) {
            return ResponseEntity.notFound().build();
        }

        return advanceStatus(shipment, body.get("status"), principalEmail(jwt));
    }

    private ResponseEntity<?> advanceStatus(
            Shipment shipment,
            String requestedStatus,
            String changedBy) {

        if (requestedStatus == null || requestedStatus.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "El campo 'status' es obligatorio."
            ));
        }

        String newStatus = requestedStatus.toUpperCase();
        if (!List.of("EN_TRANSITO", "ENTREGADO").contains(newStatus)) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Estado no permitido. Use EN_TRANSITO o ENTREGADO."
            ));
        }

        String previousStatus = shipment.getStatus();
        String expectedStatus = switch (previousStatus) {
            case "CREADO" -> "EN_TRANSITO";
            case "EN_TRANSITO" -> "ENTREGADO";
            default -> null;
        };
        if (!newStatus.equals(expectedStatus)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                    "error", "Transicion de estado no permitida",
                    "detail", "El envio en estado " + previousStatus
                            + (expectedStatus == null
                            ? " ya no admite cambios."
                            : " solo puede avanzar a " + expectedStatus + ".")
            ));
        }

        shipment.setStatus(newStatus);
        if ("ENTREGADO".equals(newStatus)) {
            shipment.setDeliveredAt(LocalDateTime.now());
        }
        Shipment updated = shipmentRepository.save(shipment);
        String actor = changedBy != null ? changedBy : "usuario@rutaexpress.cl";
        historyRepository.save(new ShipmentStatusHistory(
                updated.getId(), updated.getTrackingCode(), previousStatus,
                newStatus, actor));
        eventPublisher.publishStatusChanged(updated, previousStatus);

        return ResponseEntity.ok(updated);
    }

    private String principalEmail(Jwt jwt) {
        if (jwt == null) {
            return null;
        }
        for (String claim : List.of("preferred_username", "upn", "email")) {
            String value = jwt.getClaimAsString(claim);
            if (value != null && !value.isBlank()) {
                return value.trim().toLowerCase();
            }
        }
        return null;
    }
}
