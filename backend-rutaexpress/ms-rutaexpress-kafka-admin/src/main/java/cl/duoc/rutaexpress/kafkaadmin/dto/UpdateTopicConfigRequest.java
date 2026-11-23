package cl.duoc.rutaexpress.kafkaadmin.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

public record UpdateTopicConfigRequest(
        @Min(60_000) Long retentionMs,

        @Pattern(
                regexp = "^(delete|compact|compact,delete|delete,compact)$",
                message = "cleanupPolicy debe ser delete, compact o compact,delete")
        String cleanupPolicy,

        @Min(1) @Max(2) Integer minInSyncReplicas) {
}
