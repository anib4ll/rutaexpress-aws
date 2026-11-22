package cl.duoc.rutaexpress.kafkaadmin.dto;

import java.util.List;

public record ConsumerGroupDetailsResponse(
        String groupId,
        String state,
        int members,
        List<PartitionOffsetResponse> offsets) {
}
