package cl.duoc.rutaexpress.notifications.messaging;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.TopicPartition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConsumerErrorConfig {

    private static final Logger log = LoggerFactory.getLogger(KafkaConsumerErrorConfig.class);
    private static final long RETRY_INTERVAL_MS = 1_000L;
    private static final long MAX_RETRY_ATTEMPTS = 2L;

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(
            KafkaTemplate<String, ShipmentEvent> kafkaTemplate,
            @Value("${rutaexpress.kafka.topics.shipment-events-dlt}") String deadLetterTopic) {

        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                kafkaTemplate,
                (record, exception) -> deadLetterDestination(record, exception, deadLetterTopic));
        recoverer.setFailIfSendResultIsError(true);

        FixedBackOff backOff = new FixedBackOff(RETRY_INTERVAL_MS, MAX_RETRY_ATTEMPTS);
        DefaultErrorHandler errorHandler = new DefaultErrorHandler(recoverer, backOff);
        errorHandler.setCommitRecovered(true);
        errorHandler.setAckAfterHandle(true);
        errorHandler.setRetryListeners(this::logRetryAttempt);
        return errorHandler;
    }

    private TopicPartition deadLetterDestination(
            ConsumerRecord<?, ?> record,
            Exception exception,
            String deadLetterTopic) {
        log.error(
                "Reintentos Kafka agotados; evento enviado a DLT: key={}, topic={}, partition={}, offset={}",
                record.key(),
                deadLetterTopic,
                record.partition(),
                record.offset(),
                exception);
        return new TopicPartition(deadLetterTopic, record.partition());
    }

    private void logRetryAttempt(
            ConsumerRecord<?, ?> record,
            Exception exception,
            int deliveryAttempt) {
        log.warn(
                "Fallo Kafka: intento={}/3, key={}, partition={}, offset={}, causa={}",
                deliveryAttempt,
                record.key(),
                record.partition(),
                record.offset(),
                exception.getMessage());
    }
}
