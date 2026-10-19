package cl.duoc.rutaexpress.notifications.messaging;

import cl.duoc.rutaexpress.notifications.model.NotificationAudit;
import cl.duoc.rutaexpress.notifications.repository.NotificationAuditRepository;
import com.rabbitmq.client.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class ShipmentEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(ShipmentEventConsumer.class);
    private final RetryTemplate retryTemplate;
    private final boolean simulateFailure;
    private final NotificationAuditRepository auditRepository;

    public ShipmentEventConsumer(
            RetryTemplate notificationRetryTemplate,
            NotificationAuditRepository auditRepository,
            @Value("${rutaexpress.notifications.simulate-failure:false}") boolean simulateFailure) {
        this.retryTemplate = notificationRetryTemplate;
        this.auditRepository = auditRepository;
        this.simulateFailure = simulateFailure;
    }

    @RabbitListener(
            queues = RabbitTopology.NOTIFICATIONS_QUEUE,
            containerFactory = "manualAckListenerFactory")
    public void consume(ShipmentEvent event, Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        String notificationEmail = notificationEmail(event);

        try {
            retryTemplate.execute(context -> {
                int attempt = context.getRetryCount() + 1;
                log.info(
                        "Procesando notificacion: intento={}, eventId={}, eventType={}, trackingCode={}",
                        attempt,
                        event.eventId(),
                        event.eventType(),
                        event.trackingCode());

                processNotification(event);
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

    private void processNotification(ShipmentEvent event) {
        if (simulateFailure) {
            throw new IllegalStateException("Fallo controlado para comprobar retry y DLQ");
        }

        if (!auditRepository.existsByEventId(event.eventId())) {
            String notificationEmail = notificationEmail(event);
            auditRepository.save(new NotificationAudit(
                    event.eventId(), event.eventType(), event.shipmentId(), event.trackingCode(),
                    event.previousStatus(), event.currentStatus(), notificationEmail, event.occurredAt()));
        }

        log.info(
                "Notificacion procesada: eventType={}, trackingCode={}, status={}, email={}",
                event.eventType(),
                event.trackingCode(),
                event.currentStatus(),
                notificationEmail(event));
    }

    private String notificationEmail(ShipmentEvent event) {
        return event.recipientEmail() != null && !event.recipientEmail().isBlank()
                ? event.recipientEmail()
                : event.senderEmail();
    }
}
