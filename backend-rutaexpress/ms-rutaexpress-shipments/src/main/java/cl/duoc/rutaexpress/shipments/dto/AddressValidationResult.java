package cl.duoc.rutaexpress.shipments.dto;

public record AddressValidationResult(
        boolean valid,
        String formattedAddress,
        Double latitude,
        Double longitude,
        String message) {
}
