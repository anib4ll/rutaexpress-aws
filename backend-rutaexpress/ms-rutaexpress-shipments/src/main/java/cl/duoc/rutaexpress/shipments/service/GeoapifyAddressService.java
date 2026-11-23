package cl.duoc.rutaexpress.shipments.service;

import cl.duoc.rutaexpress.shipments.dto.AddressValidationRequest;
import cl.duoc.rutaexpress.shipments.dto.AddressValidationResult;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.text.Normalizer;
import java.util.Locale;

@Service
public class GeoapifyAddressService {
    private final RestClient restClient;
    private final String apiKey;

    public GeoapifyAddressService(@Value("${geoapify.api-key:}") String apiKey) {
        this.apiKey = apiKey;
        this.restClient = RestClient.builder()
                .baseUrl("https://api.geoapify.com/v1/geocode")
                .build();
    }

    public AddressValidationResult validate(AddressValidationRequest request) {
        if (apiKey == null || apiKey.isBlank()) {
            return new AddressValidationResult(false, null, null, null,
                    "El servicio de geocodificacion no esta configurado.");
        }

        String query = String.join(", ", request.street() + " " + request.streetNumber(),
                request.commune(), request.region(), "Chile");

        try {
            JsonNode response = restClient.get()
                    .uri(uriBuilder -> uriBuilder.path("/search")
                            .queryParam("text", query)
                            .queryParam("filter", "countrycode:cl")
                            .queryParam("format", "json")
                            .queryParam("limit", 3)
                            .queryParam("apiKey", apiKey)
                            .build())
                    .retrieve()
                    .body(JsonNode.class);

            JsonNode results = response == null ? null : response.path("results");
            if (results == null || !results.isArray() || results.isEmpty()) {
                return new AddressValidationResult(false, null, null, null,
                        "No se encontro una direccion coincidente.");
            }

            for (JsonNode result : results) {
                String formatted = result.path("formatted").asText("");
                String searchable = normalize(formatted + " " + result.path("city").asText("")
                        + " " + result.path("county").asText("") + " " + result.path("state").asText(""));
                if (searchable.contains(normalize(request.commune()))) {
                    return new AddressValidationResult(true, formatted,
                            result.path("lat").asDouble(), result.path("lon").asDouble(),
                            "Direccion validada geograficamente.");
                }
            }

            return new AddressValidationResult(false, null, null, null,
                    "La direccion encontrada no pertenece a la comuna seleccionada.");
        } catch (Exception ex) {
            return new AddressValidationResult(false, null, null, null,
                    "No fue posible consultar el servicio de direcciones.");
        }
    }

    private String normalize(String value) {
        return Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }
}
