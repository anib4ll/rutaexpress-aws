package cl.duoc.rutaexpress.notifications.messaging;

import java.time.Instant;
import java.util.UUID;

public record ShipmentEvent(
        UUID eventId,
        String eventType,
        Long shipmentId,
        String trackingCode,
        String previousStatus,
        String currentStatus,
        String senderEmail,
        String recipientEmail,
        Instant occurredAt) {
}
