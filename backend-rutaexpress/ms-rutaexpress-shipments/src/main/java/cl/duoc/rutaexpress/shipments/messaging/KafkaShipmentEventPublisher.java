package cl.duoc.rutaexpress.shipments.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class KafkaShipmentEventPublisher {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(KafkaShipmentEventPublisher.class);

    private final KafkaTemplate<String, ShipmentEvent> kafkaTemplate;
    private final KafkaTopicProperties topicProperties;

    public KafkaShipmentEventPublisher(
            KafkaTemplate<String, ShipmentEvent> kafkaTemplate,
            KafkaTopicProperties topicProperties) {
        this.kafkaTemplate = kafkaTemplate;
        this.topicProperties = topicProperties;
    }

    public void publish(ShipmentEvent event) {
        String topic = topicProperties.topics().shipmentEvents().name();
        String key = event.trackingCode();

        kafkaTemplate.send(topic, key, event)
                .whenComplete((result, exception) -> {
                    if (exception != null) {
                        LOGGER.error(
                                "Error publicando evento Kafka: eventId={}, trackingCode={}",
                                event.eventId(), key, exception);
                        return;
                    }

                    LOGGER.info(
                            "Evento Kafka publicado: eventType={}, trackingCode={}, "
                                    + "topic={}, partition={}, offset={}",
                            event.eventType(),
                            key,
                            result.getRecordMetadata().topic(),
                            result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset());
                });
    }
}
