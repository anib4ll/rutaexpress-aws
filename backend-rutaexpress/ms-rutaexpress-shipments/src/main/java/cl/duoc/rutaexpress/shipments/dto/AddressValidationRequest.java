package cl.duoc.rutaexpress.shipments.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AddressValidationRequest(
        @NotBlank String country,
        @NotBlank String region,
        @NotBlank String commune,
        @NotBlank @Size(min = 3, max = 120)
        @Pattern(regexp = "^[\\p{L}0-9 .,'-]+$", message = "La calle contiene caracteres no permitidos")
        String street,
        @NotBlank @Pattern(regexp = "^[0-9]{1,6}[A-Za-z]?$", message = "El numero debe ser valido")
        String streetNumber,
        @Size(max = 120) String addressReference) {
}
