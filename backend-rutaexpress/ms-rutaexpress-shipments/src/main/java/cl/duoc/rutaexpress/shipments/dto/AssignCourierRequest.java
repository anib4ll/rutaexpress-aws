package cl.duoc.rutaexpress.shipments.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AssignCourierRequest(
        @NotBlank(message = "El correo del repartidor es obligatorio")
        @Email(message = "El correo del repartidor no es valido")
        @Size(max = 150, message = "El correo del repartidor es demasiado largo")
        String courierEmail
) {
}
