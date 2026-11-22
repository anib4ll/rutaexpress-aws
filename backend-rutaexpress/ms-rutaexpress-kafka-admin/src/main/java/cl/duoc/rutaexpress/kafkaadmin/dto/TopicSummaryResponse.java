package cl.duoc.rutaexpress.kafkaadmin.dto;

public record TopicSummaryResponse(
        String name,
        int partitions,
        int replicationFactor) {
}
