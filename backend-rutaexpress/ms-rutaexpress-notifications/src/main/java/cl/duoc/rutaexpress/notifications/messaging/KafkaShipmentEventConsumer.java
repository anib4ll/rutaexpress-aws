package cl.duoc.rutaexpress.notifications.messaging;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
public class KafkaShipmentEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(KafkaShipmentEventConsumer.class);

    private final NotificationProcessor notificationProcessor;

    public KafkaShipmentEventConsumer(NotificationProcessor notificationProcessor) {
        this.notificationProcessor = notificationProcessor;
    }

    @KafkaListener(
            topics = "${rutaexpress.kafka.topics.shipment-events}",
            groupId = "${spring.kafka.consumer.group-id}")
    public void consume(
            ConsumerRecord<String, ShipmentEvent> record,
            Acknowledgment acknowledgment) {

        ShipmentEvent event = record.value();
        log.info(
                "Evento Kafka recibido: key={}, eventType={}, trackingCode={}, partition={}, offset={}",
                record.key(),
                event.eventType(),
                event.trackingCode(),
                record.partition(),
                record.offset());

        try {
            boolean processed = notificationProcessor.process(event, "KAFKA");
            acknowledgment.acknowledge();
            log.info(
                    "Offset Kafka confirmado: trackingCode={}, partition={}, offset={}, nuevo={}",
                    event.trackingCode(),
                    record.partition(),
                    record.offset(),
                    processed);
        } catch (Exception exception) {
            log.error(
                    "Error procesando evento Kafka; offset no confirmado: eventId={}, partition={}, offset={}",
                    event.eventId(),
                    record.partition(),
                    record.offset(),
                    exception);
            throw exception;
        }
    }
}
