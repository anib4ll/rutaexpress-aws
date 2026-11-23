package cl.duoc.rutaexpress.shipments.messaging;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "rutaexpress.kafka")
public record KafkaTopicProperties(Topics topics) {

    public record Topics(
            Topic shipmentEvents,
            Topic deadLetter
    ) {
    }

    public record Topic(
            String name,
            int partitions,
            int replicas,
            long retentionMs,
            String cleanupPolicy,
            int minInSyncReplicas) {
    }
}
