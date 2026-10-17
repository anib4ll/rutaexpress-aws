package cl.duoc.rutaexpress.shipments.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CreateShipmentRequest(
    @NotBlank(message = "La descripcion es obligatoria")
    @Size(max = 255, message = "La descripcion no puede superar 255 caracteres")
    String description,
        @NotBlank(message = "El pais es obligatorio")
        String country,

        @NotBlank(message = "La region es obligatoria")
        String region,

        @NotBlank(message = "La comuna es obligatoria")
        String commune,

        @NotBlank(message = "La calle es obligatoria")
        @Size(max = 120, message = "La calle no puede superar 120 caracteres")
        String street,

        @NotBlank(message = "El numero es obligatorio")
        @Pattern(regexp = "^[0-9]{1,6}[A-Za-z]?$",
                message = "El numero debe contener entre 1 y 6 digitos y opcionalmente una letra")
        String streetNumber,

        @Size(max = 120, message = "La referencia no puede superar 120 caracteres")
        String addressReference,
    @Pattern(regexp = "^$|^RTX-[A-Z0-9]{8}$", message = "El tracking debe usar el formato RTX-XXXXXXXX")
    String trackingCode,
    @Pattern(regexp = "^$|CREADO|EN_TRANSITO|ENTREGADO", message = "Estado no permitido")
        String status
) {
    public AddressValidationRequest address() {
        return new AddressValidationRequest(country, region, commune, street, streetNumber, addressReference);
    }
}
