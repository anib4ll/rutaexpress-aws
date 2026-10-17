package cl.duoc.rutaexpress.rabbitadmin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateBindingRequest(
        @NotBlank @Size(max = 120) @Pattern(regexp = "^[a-zA-Z0-9._-]+$") String queue,
        @NotBlank @Size(max = 120) @Pattern(regexp = "^[a-zA-Z0-9._-]+$") String exchange,
        @Size(max = 120) @Pattern(regexp = "^[a-zA-Z0-9.*#_-]*$") String routingKey) {
}
