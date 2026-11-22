package cl.duoc.rutaexpress.kafkaadmin.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateTopicRequest(
        @NotBlank
        @Size(max = 249)
        @Pattern(
                regexp = "^(?!\\.{1,2}$)[a-zA-Z0-9._-]+$",
                message = "El nombre solo permite letras, numeros, punto, guion y guion bajo")
        String name,

        @Min(1) @Max(100) int partitions,
        @Min(1) @Max(2) int replicationFactor,
        @Min(60_000) long retentionMs,

        @NotBlank
        @Pattern(
                regexp = "^(delete|compact|compact,delete|delete,compact)$",
                message = "cleanupPolicy debe ser delete, compact o compact,delete")
        String cleanupPolicy,

        @Min(1) @Max(2) int minInSyncReplicas) {
}
