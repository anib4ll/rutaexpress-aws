package cl.duoc.rutaexpress.shipments.messaging;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class RabbitShipmentEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public RabbitShipmentEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publish(String routingKey, ShipmentEvent event) {
        rabbitTemplate.convertAndSend(
                RabbitTopology.SHIPMENTS_EXCHANGE,
                routingKey,
                event
        );
    }
}
