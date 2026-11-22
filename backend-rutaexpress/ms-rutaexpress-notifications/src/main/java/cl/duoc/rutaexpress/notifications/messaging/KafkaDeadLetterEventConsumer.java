package cl.duoc.rutaexpress.notifications.messaging;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
public class KafkaDeadLetterEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(KafkaDeadLetterEventConsumer.class);

    @KafkaListener(
            topics = "${rutaexpress.kafka.topics.shipment-events-dlt}",
            groupId = "${rutaexpress.kafka.groups.dead-letter-monitor}")
    public void monitor(
            ConsumerRecord<String, ShipmentEvent> record,
            Acknowledgment acknowledgment) {

        ShipmentEvent event = record.value();
        log.error(
                "Evento en DLT requiere revision manual: key={}, eventId={}, eventType={}, "
                        + "trackingCode={}, partition={}, offset={}",
                record.key(),
                event.eventId(),
                event.eventType(),
                event.trackingCode(),
                record.partition(),
                record.offset());

        acknowledgment.acknowledge();
        log.info(
                "Offset DLT confirmado por monitor: trackingCode={}, partition={}, offset={}",
                event.trackingCode(),
                record.partition(),
                record.offset());
    }
}
