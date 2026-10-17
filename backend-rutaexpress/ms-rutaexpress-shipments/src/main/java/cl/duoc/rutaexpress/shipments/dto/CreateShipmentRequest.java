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
    @NotBlank(message = "La direccion de destino es obligatoria")
    @Size(max = 200, message = "La direccion no puede superar 200 caracteres")
    String recipientAddress,
    @Pattern(regexp = "^$|^RTX-[A-Z0-9]{8}$", message = "El tracking debe usar el formato RTX-XXXXXXXX")
    String trackingCode,
    @Pattern(regexp = "^$|CREADO|EN_TRANSITO|ENTREGADO", message = "Estado no permitido")
    String status
) {}
