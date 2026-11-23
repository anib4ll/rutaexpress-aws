package cl.duoc.rutaexpress.shipments.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Email;
import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CreateShipmentRequest(
    @NotBlank(message = "La descripcion es obligatoria")
    @Size(max = 255, message = "La descripcion no puede superar 255 caracteres")
    String description,

        @NotBlank(message = "El nombre del destinatario es obligatorio")
        @Size(min = 3, max = 120, message = "El nombre debe contener entre 3 y 120 caracteres")
        @Pattern(regexp = "^[\\p{L} .'-]+$", message = "El nombre contiene caracteres no permitidos")
        String recipientName,

        @NotBlank(message = "El telefono del destinatario es obligatorio")
        @Pattern(regexp = "^\\+?[0-9 ]{8,16}$", message = "Ingresa un telefono valido")
        String recipientPhone,

        @NotBlank(message = "El correo del destinatario es obligatorio")
        @Email(message = "Ingresa un correo valido")
        @Size(max = 150, message = "El correo no puede superar 150 caracteres")
        String recipientEmail,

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

        @NotBlank(message = "El tipo de carga es obligatorio")
        @Pattern(regexp = "DOCUMENTOS|PAQUETE|FRAGIL|MUEBLES", message = "Tipo de carga no permitido")
        String packageType,

        @NotNull(message = "El peso es obligatorio")
        @DecimalMin(value = "0.1", message = "El peso minimo es 0.1 kg")
        @DecimalMax(value = "500", message = "El peso maximo es 500 kg")
        BigDecimal weightKg,

        @NotBlank(message = "La modalidad de servicio es obligatoria")
        @Pattern(regexp = "ESTANDAR|EXPRESS", message = "Modalidad de servicio no permitida")
        String serviceType,
    @Pattern(regexp = "^$|^RTX-[A-Z0-9]{8}$", message = "El tracking debe usar el formato RTX-XXXXXXXX")
    String trackingCode,
    @Pattern(regexp = "^$|CREADO|EN_TRANSITO|ENTREGADO", message = "Estado no permitido")
        String status
) {
    public AddressValidationRequest address() {
        return new AddressValidationRequest(country, region, commune, street, streetNumber, addressReference);
    }
}
