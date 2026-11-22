package cl.duoc.rutaexpress.shipments.messaging;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.config.TopicConfig;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
@EnableConfigurationProperties(KafkaTopicProperties.class)
public class KafkaTopicConfig {

    @Bean
    public NewTopic shipmentEventsTopic(KafkaTopicProperties properties) {
        return buildTopic(properties.topics().shipmentEvents());
    }

    @Bean
    public NewTopic shipmentEventsDeadLetterTopic(KafkaTopicProperties properties) {
        return buildTopic(properties.topics().deadLetter());
    }

    private NewTopic buildTopic(KafkaTopicProperties.Topic topic) {
        return TopicBuilder
                .name(topic.name())
                .partitions(topic.partitions())
                .replicas(topic.replicas())
                .config(
                        TopicConfig.RETENTION_MS_CONFIG,
                        String.valueOf(topic.retentionMs())
                )
                .config(TopicConfig.CLEANUP_POLICY_CONFIG, topic.cleanupPolicy())
                .config(
                        TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG,
                        String.valueOf(topic.minInSyncReplicas())
                )
                .build();
    }
}
