package cl.duoc.rutaexpress.notifications.messaging;

import com.rabbitmq.client.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class ShipmentEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(ShipmentEventConsumer.class);

    @RabbitListener(
            queues = RabbitTopology.NOTIFICATIONS_QUEUE,
            containerFactory = "manualAckListenerFactory")
    public void consume(ShipmentEvent event, Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();

        log.info(
                "Notificacion procesada: eventType={}, trackingCode={}, status={}, email={}",
                event.eventType(),
                event.trackingCode(),
                event.currentStatus(),
                event.senderEmail());

        channel.basicAck(deliveryTag, false);
    }
}
