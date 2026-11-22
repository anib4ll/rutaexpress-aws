package cl.duoc.rutaexpress.kafkaadmin.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record UpdatePartitionsRequest(@Min(1) @Max(100) int totalPartitions) {
}
