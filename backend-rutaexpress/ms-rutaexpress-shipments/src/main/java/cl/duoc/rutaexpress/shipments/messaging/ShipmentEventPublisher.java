package cl.duoc.rutaexpress.shipments.messaging;

import cl.duoc.rutaexpress.shipments.model.Shipment;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class ShipmentEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public ShipmentEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishCreated(Shipment shipment) {
        publish(RabbitTopology.SHIPMENT_CREATED_KEY, "SHIPMENT_CREATED", shipment, null);
    }

    public void publishStatusChanged(Shipment shipment, String previousStatus) {
        publish(
                RabbitTopology.SHIPMENT_STATUS_CHANGED_KEY,
                "SHIPMENT_STATUS_CHANGED",
                shipment,
                previousStatus);
    }

    private void publish(
            String routingKey,
            String eventType,
            Shipment shipment,
            String previousStatus) {

        ShipmentEvent event = new ShipmentEvent(
                UUID.randomUUID(),
                eventType,
                shipment.getId(),
                shipment.getTrackingCode(),
                previousStatus,
                shipment.getStatus(),
                shipment.getSenderEmail(),
                shipment.getRecipientEmail(),
                Instant.now());

        rabbitTemplate.convertAndSend(
                RabbitTopology.SHIPMENTS_EXCHANGE,
                routingKey,
                event);
    }
}
