package cl.duoc.rutaexpress.shipments.controller;

import cl.duoc.rutaexpress.shipments.model.Shipment;
import cl.duoc.rutaexpress.shipments.repository.ShipmentRepository;
import cl.duoc.rutaexpress.shipments.repository.ShipmentStatusHistoryRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/public/shipments")
public class PublicTrackingController {
    private final ShipmentRepository shipmentRepository;
    private final ShipmentStatusHistoryRepository historyRepository;

    public PublicTrackingController(ShipmentRepository shipmentRepository,
                                    ShipmentStatusHistoryRepository historyRepository) {
        this.shipmentRepository = shipmentRepository;
        this.historyRepository = historyRepository;
    }

    @GetMapping("/{trackingCode}")
    public ResponseEntity<?> track(@PathVariable String trackingCode) {
        String normalized = trackingCode.trim().toUpperCase(Locale.ROOT);
        if (!normalized.matches("RTX-[A-Z0-9]{8}")) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "El codigo debe usar el formato RTX-XXXXXXXX."));
        }

        Shipment shipment = shipmentRepository.findByTrackingCode(normalized).orElse(null);
        if (shipment == null) {
            return ResponseEntity.notFound().build();
        }

        List<Map<String, Object>> timeline = historyRepository
                .findByShipmentIdOrderByChangedAtAsc(shipment.getId())
                .stream()
                .map(item -> Map.<String, Object>of(
                        "status", item.getCurrentStatus(),
                        "occurredAt", item.getChangedAt()))
                .toList();

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("trackingCode", shipment.getTrackingCode());
        response.put("status", shipment.getStatus());
        response.put("destinationRegion", shipment.getDestinationRegion());
        response.put("destinationCommune", shipment.getDestinationCommune());
        response.put("serviceType", shipment.getServiceType());
        response.put("createdAt", shipment.getCreatedAt());
        response.put("timeline", timeline);
        return ResponseEntity.ok(response);
    }
}
