package cl.duoc.rutaexpress.kafkaadmin.dto;

import java.util.List;

public record PartitionInfoResponse(
        int partition,
        int leader,
        List<Integer> replicas,
        List<Integer> inSyncReplicas) {
}
