package cl.duoc.rutaexpress.rabbitadmin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateQueueRequest(
        @NotBlank @Size(max = 120)
        @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "solo permite letras, numeros, punto, guion y guion bajo")
        String name,
        boolean durable) {
}
