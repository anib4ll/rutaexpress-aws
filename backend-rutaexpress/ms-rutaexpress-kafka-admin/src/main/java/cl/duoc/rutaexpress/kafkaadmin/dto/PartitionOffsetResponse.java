package cl.duoc.rutaexpress.kafkaadmin.dto;

public record PartitionOffsetResponse(
        String topic,
        int partition,
        long currentOffset,
        long logEndOffset,
        long lag) {
}
