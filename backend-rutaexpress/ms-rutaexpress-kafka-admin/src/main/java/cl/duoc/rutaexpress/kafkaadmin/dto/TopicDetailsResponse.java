package cl.duoc.rutaexpress.kafkaadmin.dto;

import java.util.List;
import java.util.Map;

public record TopicDetailsResponse(
        String name,
        int partitions,
        int replicationFactor,
        Map<String, String> configurations,
        List<PartitionInfoResponse> partitionDetails) {
}
