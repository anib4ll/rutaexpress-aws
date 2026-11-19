package cl.duoc.rutaexpress.notifications.messaging;

import com.rabbitmq.client.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class ShipmentEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(ShipmentEventConsumer.class);
    private final RetryTemplate retryTemplate;
    private final NotificationProcessor notificationProcessor;

    public ShipmentEventConsumer(
            RetryTemplate notificationRetryTemplate,
            NotificationProcessor notificationProcessor) {
        this.retryTemplate = notificationRetryTemplate;
        this.notificationProcessor = notificationProcessor;
    }

    @RabbitListener(
            queues = RabbitTopology.NOTIFICATIONS_QUEUE,
            containerFactory = "manualAckListenerFactory")
    public void consume(ShipmentEvent event, Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        String notificationEmail = notificationProcessor.notificationEmail(event);

        try {
            retryTemplate.execute(context -> {
                int attempt = context.getRetryCount() + 1;
                log.info(
                        "Procesando notificacion: intento={}, eventId={}, eventType={}, trackingCode={}",
                        attempt,
                        event.eventId(),
                        event.eventType(),
                        event.trackingCode());

                notificationProcessor.process(event, "RABBITMQ");
                return null;
            });

            channel.basicAck(deliveryTag, false);
            log.info(
                    "ACK enviado: eventType={}, trackingCode={}, status={}, email={}",
                    event.eventType(),
                    event.trackingCode(),
                    event.currentStatus(),
                    notificationEmail);
        } catch (Exception exception) {
            log.error(
                    "Reintentos agotados. NACK sin requeue; evento enviado a DLQ: eventId={}, trackingCode={}",
                    event.eventId(),
                    event.trackingCode(),
                    exception);
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
