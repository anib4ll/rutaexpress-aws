package cl.duoc.rutaexpress.kafkaadmin.service;

import cl.duoc.rutaexpress.kafkaadmin.dto.ConsumerGroupDetailsResponse;
import cl.duoc.rutaexpress.kafkaadmin.dto.ConsumerGroupSummaryResponse;
import cl.duoc.rutaexpress.kafkaadmin.dto.CreateTopicRequest;
import cl.duoc.rutaexpress.kafkaadmin.dto.PartitionInfoResponse;
import cl.duoc.rutaexpress.kafkaadmin.dto.PartitionOffsetResponse;
import cl.duoc.rutaexpress.kafkaadmin.dto.TopicDetailsResponse;
import cl.duoc.rutaexpress.kafkaadmin.dto.TopicSummaryResponse;
import cl.duoc.rutaexpress.kafkaadmin.dto.UpdatePartitionsRequest;
import cl.duoc.rutaexpress.kafkaadmin.dto.UpdateTopicConfigRequest;
import cl.duoc.rutaexpress.kafkaadmin.exception.KafkaAdminOperationException;
import cl.duoc.rutaexpress.kafkaadmin.exception.ResourceConflictException;
import cl.duoc.rutaexpress.kafkaadmin.exception.ResourceNotFoundException;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AlterConfigOp;
import org.apache.kafka.clients.admin.Config;
import org.apache.kafka.clients.admin.ConfigEntry;
import org.apache.kafka.clients.admin.ConsumerGroupDescription;
import org.apache.kafka.clients.admin.ConsumerGroupListing;
import org.apache.kafka.clients.admin.ListOffsetsResult;
import org.apache.kafka.clients.admin.NewPartitions;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.admin.OffsetSpec;
import org.apache.kafka.clients.admin.TopicDescription;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.KafkaFuture;
import org.apache.kafka.common.Node;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.config.ConfigResource;
import org.apache.kafka.common.config.TopicConfig;
import org.apache.kafka.common.errors.GroupIdNotFoundException;
import org.apache.kafka.common.errors.InvalidConfigurationException;
import org.apache.kafka.common.errors.InvalidPartitionsException;
import org.apache.kafka.common.errors.InvalidReplicationFactorException;
import org.apache.kafka.common.errors.TopicExistsException;
import org.apache.kafka.common.errors.UnknownTopicOrPartitionException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
public class KafkaAdminService {

    private final AdminClient adminClient;
    private final long timeoutSeconds;

    public KafkaAdminService(
            AdminClient adminClient,
            @Value("${rutaexpress.kafka-admin.operation-timeout-seconds:10}") long timeoutSeconds) {
        this.adminClient = adminClient;
        this.timeoutSeconds = timeoutSeconds;
    }

    public List<TopicSummaryResponse> listTopics() {
        Set<String> names = await(adminClient.listTopics().names(), "listar los topicos");
        if (names.isEmpty()) {
            return List.of();
        }

        Map<String, TopicDescription> descriptions = await(
                adminClient.describeTopics(names).allTopicNames(),
                "describir los topicos");

        return descriptions.values().stream()
                .map(this::toSummary)
                .sorted(Comparator.comparing(TopicSummaryResponse::name))
                .toList();
    }

    public TopicDetailsResponse describeTopic(String topicName) {
        TopicDescription description = topicDescription(topicName);
        ConfigResource resource = topicResource(topicName);
        Config config = await(
                adminClient.describeConfigs(Set.of(resource)).all(),
                "consultar la configuracion del topico").get(resource);

        Map<String, String> configurations = new LinkedHashMap<>();
        config.entries().stream()
                .filter(entry -> entry.value() != null)
                .sorted(Comparator.comparing(ConfigEntry::name))
                .forEach(entry -> configurations.put(entry.name(), entry.value()));

        List<PartitionInfoResponse> partitions = description.partitions().stream()
                .map(info -> new PartitionInfoResponse(
                        info.partition(),
                        nodeId(info.leader()),
                        info.replicas().stream().map(Node::id).toList(),
                        info.isr().stream().map(Node::id).toList()))
                .toList();

        int replicationFactor = partitions.isEmpty() ? 0 : partitions.get(0).replicas().size();
        return new TopicDetailsResponse(
                description.name(),
                partitions.size(),
                replicationFactor,
                configurations,
                partitions);
    }

    public TopicDetailsResponse createTopic(CreateTopicRequest request) {
        validateManagedTopic(request.name());
        if (request.minInSyncReplicas() > request.replicationFactor()) {
            throw new IllegalArgumentException(
                    "minInSyncReplicas no puede ser mayor que replicationFactor");
        }

        NewTopic topic = new NewTopic(
                request.name(),
                request.partitions(),
                (short) request.replicationFactor());
        topic.configs(Map.of(
                TopicConfig.RETENTION_MS_CONFIG, String.valueOf(request.retentionMs()),
                TopicConfig.CLEANUP_POLICY_CONFIG, request.cleanupPolicy(),
                TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG,
                String.valueOf(request.minInSyncReplicas())));

        await(adminClient.createTopics(List.of(topic)).all(), "crear el topico " + request.name());
        return describeTopic(request.name());
    }

    public TopicDetailsResponse updateTopicConfig(
            String topicName,
            UpdateTopicConfigRequest request) {
        validateManagedTopic(topicName);
        topicDescription(topicName);

        List<AlterConfigOp> operations = new ArrayList<>();
        addSetOperation(
                operations,
                TopicConfig.RETENTION_MS_CONFIG,
                request.retentionMs() == null ? null : String.valueOf(request.retentionMs()));
        addSetOperation(
                operations,
                TopicConfig.CLEANUP_POLICY_CONFIG,
                request.cleanupPolicy());
        addSetOperation(
                operations,
                TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG,
                request.minInSyncReplicas() == null
                        ? null
                        : String.valueOf(request.minInSyncReplicas()));

        if (operations.isEmpty()) {
            throw new IllegalArgumentException("Debe indicar al menos una configuracion para modificar");
        }

        ConfigResource resource = topicResource(topicName);
        await(
                adminClient.incrementalAlterConfigs(Map.of(resource, operations)).all(),
                "actualizar la configuracion del topico " + topicName);
        return describeTopic(topicName);
    }

    public TopicDetailsResponse increasePartitions(
            String topicName,
            UpdatePartitionsRequest request) {
        validateManagedTopic(topicName);
        TopicDescription description = topicDescription(topicName);
        int currentPartitions = description.partitions().size();
        if (request.totalPartitions() <= currentPartitions) {
            throw new IllegalArgumentException(
                    "Kafka solo permite aumentar particiones; el topico ya posee "
                            + currentPartitions);
        }

        await(
                adminClient.createPartitions(Map.of(
                        topicName,
                        NewPartitions.increaseTo(request.totalPartitions()))).all(),
                "aumentar las particiones del topico " + topicName);
        return describeTopic(topicName);
    }

    public Map<String, Object> deleteTopic(String topicName) {
        validateManagedTopic(topicName);
        topicDescription(topicName);
        await(adminClient.deleteTopics(List.of(topicName)).all(), "eliminar el topico " + topicName);
        return Map.of("resource", "topic", "name", topicName, "deleted", true);
    }

    public List<ConsumerGroupSummaryResponse> listConsumerGroups() {
        Collection<ConsumerGroupListing> groups = await(
                adminClient.listConsumerGroups().all(),
                "listar los consumer groups");
        return groups.stream()
                .map(group -> new ConsumerGroupSummaryResponse(
                        group.groupId(),
                        group.state().map(state -> state.name()).orElse("UNKNOWN")))
                .sorted(Comparator.comparing(ConsumerGroupSummaryResponse::groupId))
                .toList();
    }

    public ConsumerGroupDetailsResponse describeConsumerGroup(String groupId) {
        ConsumerGroupDescription description = await(
                adminClient.describeConsumerGroups(List.of(groupId)).all(),
                "describir el consumer group " + groupId).get(groupId);

        Map<TopicPartition, OffsetAndMetadata> committedOffsets = await(
                adminClient.listConsumerGroupOffsets(groupId).partitionsToOffsetAndMetadata(),
                "consultar offsets del consumer group " + groupId);

        Map<TopicPartition, ListOffsetsResult.ListOffsetsResultInfo> endOffsets = Map.of();
        if (!committedOffsets.isEmpty()) {
            Map<TopicPartition, OffsetSpec> offsetRequests = new LinkedHashMap<>();
            committedOffsets.keySet().forEach(partition ->
                    offsetRequests.put(partition, OffsetSpec.latest()));
            endOffsets = await(
                    adminClient.listOffsets(offsetRequests).all(),
                    "consultar el final de los topicos");
        }

        Map<TopicPartition, ListOffsetsResult.ListOffsetsResultInfo> finalEndOffsets = endOffsets;
        List<PartitionOffsetResponse> offsets = committedOffsets.entrySet().stream()
                .sorted(Comparator
                        .comparing((Map.Entry<TopicPartition, OffsetAndMetadata> entry) ->
                                entry.getKey().topic())
                        .thenComparingInt(entry -> entry.getKey().partition()))
                .map(entry -> {
                    TopicPartition partition = entry.getKey();
                    long currentOffset = entry.getValue().offset();
                    long logEndOffset = finalEndOffsets.get(partition).offset();
                    return new PartitionOffsetResponse(
                            partition.topic(),
                            partition.partition(),
                            currentOffset,
                            logEndOffset,
                            Math.max(0, logEndOffset - currentOffset));
                })
                .toList();

        return new ConsumerGroupDetailsResponse(
                groupId,
                description.state().name(),
                description.members().size(),
                offsets);
    }

    private TopicSummaryResponse toSummary(TopicDescription description) {
        int replicationFactor = description.partitions().isEmpty()
                ? 0
                : description.partitions().get(0).replicas().size();
        return new TopicSummaryResponse(
                description.name(),
                description.partitions().size(),
                replicationFactor);
    }

    private TopicDescription topicDescription(String topicName) {
        Map<String, TopicDescription> descriptions = await(
                adminClient.describeTopics(List.of(topicName)).allTopicNames(),
                "describir el topico " + topicName);
        TopicDescription description = descriptions.get(topicName);
        if (description == null) {
            throw new ResourceNotFoundException("El topico no existe: " + topicName);
        }
        return description;
    }

    private ConfigResource topicResource(String topicName) {
        return new ConfigResource(ConfigResource.Type.TOPIC, topicName);
    }

    private void addSetOperation(List<AlterConfigOp> operations, String name, String value) {
        if (value != null) {
            operations.add(new AlterConfigOp(
                    new ConfigEntry(name, value),
                    AlterConfigOp.OpType.SET));
        }
    }

    private int nodeId(Node node) {
        return node == null ? -1 : node.id();
    }

    private void validateManagedTopic(String topicName) {
        if (topicName.startsWith("__")) {
            throw new IllegalArgumentException("No se permite administrar topicos internos de Kafka");
        }
    }

    private <T> T await(KafkaFuture<T> future, String operation) {
        try {
            return future.get(timeoutSeconds, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new KafkaAdminOperationException("Operacion interrumpida al " + operation, exception);
        } catch (TimeoutException exception) {
            throw new KafkaAdminOperationException("Tiempo agotado al " + operation, exception);
        } catch (ExecutionException exception) {
            throw translate(operation, exception.getCause());
        }
    }

    private RuntimeException translate(String operation, Throwable cause) {
        if (cause instanceof TopicExistsException) {
            return new ResourceConflictException("El topico ya existe");
        }
        if (cause instanceof UnknownTopicOrPartitionException
                || cause instanceof GroupIdNotFoundException) {
            return new ResourceNotFoundException("Recurso Kafka no encontrado al " + operation);
        }
        if (cause instanceof InvalidReplicationFactorException
                || cause instanceof InvalidConfigurationException
                || cause instanceof InvalidPartitionsException) {
            return new IllegalArgumentException("Configuracion Kafka invalida: " + cause.getMessage());
        }
        return new KafkaAdminOperationException("No fue posible " + operation, cause);
    }
}
