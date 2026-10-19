package cl.duoc.rutaexpress.bff.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

@RestController
@RequestMapping("/api/public/shipments")
public class PublicTrackingController {
    private final RestClient restClient;

    public PublicTrackingController(
            @Value("${services.shipments.base-url}") String shipmentsBaseUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(shipmentsBaseUrl + "/api/public/shipments")
                .defaultStatusHandler(status -> status.isError(), (request, response) -> { })
                .build();
    }

    @GetMapping("/{trackingCode}")
    public ResponseEntity<String> track(@PathVariable String trackingCode) {
        ResponseEntity<String> upstream = restClient.get()
                .uri("/{trackingCode}", trackingCode)
                .retrieve()
                .toEntity(String.class);

        ResponseEntity.BodyBuilder response =
                ResponseEntity.status(upstream.getStatusCode());
        MediaType contentType = upstream.getHeaders().getContentType();
        if (contentType != null) {
            response.contentType(contentType);
        }
        return response.body(upstream.getBody());
    }
}
