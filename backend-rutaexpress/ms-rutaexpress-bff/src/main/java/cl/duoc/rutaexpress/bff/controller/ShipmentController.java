package cl.duoc.rutaexpress.bff.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequestMapping("/api/shipments")
public class ShipmentController {

    private final RestClient restClient;

    public ShipmentController(
            @Value("${services.shipments.base-url}") String shipmentsBaseUrl) {

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();

        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);

        requestFactory.setReadTimeout(Duration.ofSeconds(10));

        this.restClient = RestClient.builder()
                .baseUrl(shipmentsBaseUrl + "/api/shipments")
                .requestFactory(requestFactory)
                .defaultStatusHandler(HttpStatusCode::isError, (request, response) -> { })
                .build();
    }

    @GetMapping
    public ResponseEntity<String> getShipments(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader) {

        ResponseEntity<String> upstream = restClient.get()
                .header(HttpHeaders.AUTHORIZATION, authHeader)
                .retrieve()
                .toEntity(String.class);

        return cleanResponse(upstream);
    }

    @GetMapping("/dashboard")
    public ResponseEntity<String> getDashboard(
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader) {

        UriComponentsBuilder uriBuilder = UriComponentsBuilder.fromPath("/dashboard");
        if (from != null && !from.isBlank()) {
            uriBuilder.queryParam("from", from);
        }
        if (to != null && !to.isBlank()) {
            uriBuilder.queryParam("to", to);
        }

        ResponseEntity<String> upstream = restClient.get()
                .uri(uriBuilder.build().encode().toUriString())
                .header(HttpHeaders.AUTHORIZATION, authHeader)
                .retrieve()
                .toEntity(String.class);

        return cleanResponse(upstream);
    }

    @PostMapping
    public ResponseEntity<String> createShipment(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
            @RequestBody String shipmentPayload) {

        ResponseEntity<String> upstream = restClient.post()
                .header(HttpHeaders.AUTHORIZATION, authHeader)
                .contentType(MediaType.APPLICATION_JSON)
                .body(shipmentPayload)
                .retrieve()
                .toEntity(String.class);

        return cleanResponse(upstream);
    }

    @PostMapping("/validate-address")
    public ResponseEntity<String> validateAddress(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
            @RequestBody String addressPayload) {

        ResponseEntity<String> upstream = restClient.post()
                .uri("/validate-address")
                .header(HttpHeaders.AUTHORIZATION, authHeader)
                .contentType(MediaType.APPLICATION_JSON)
                .body(addressPayload)
                .retrieve()
                .toEntity(String.class);

        return cleanResponse(upstream);
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<String> getStatusHistory(
            @PathVariable Long id,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader) {

        ResponseEntity<String> upstream = restClient.get()
                .uri("/{id}/history", id)
                .header(HttpHeaders.AUTHORIZATION, authHeader)
                .retrieve()
                .toEntity(String.class);

        return cleanResponse(upstream);
    }

    @PatchMapping("/{id}/courier")
    public ResponseEntity<String> assignCourier(
            @PathVariable Long id,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
            @RequestBody String assignmentPayload) {

        ResponseEntity<String> upstream = restClient.patch()
                .uri("/{id}/courier", id)
                .header(HttpHeaders.AUTHORIZATION, authHeader)
                .contentType(MediaType.APPLICATION_JSON)
                .body(assignmentPayload)
                .retrieve()
                .toEntity(String.class);

        return cleanResponse(upstream);
    }

    @GetMapping("/deliveries/me")
    public ResponseEntity<String> getMyDeliveries(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader) {

        ResponseEntity<String> upstream = restClient.get()
                .uri("/deliveries/me")
                .header(HttpHeaders.AUTHORIZATION, authHeader)
                .retrieve()
                .toEntity(String.class);

        return cleanResponse(upstream);
    }

    @PatchMapping("/deliveries/{id}/status")
    public ResponseEntity<String> updateMyDeliveryStatus(
            @PathVariable Long id,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
            @RequestBody String statusPayload) {

        ResponseEntity<String> upstream = restClient.patch()
                .uri("/deliveries/{id}/status", id)
                .header(HttpHeaders.AUTHORIZATION, authHeader)
                .contentType(MediaType.APPLICATION_JSON)
                .body(statusPayload)
                .retrieve()
                .toEntity(String.class);

        return cleanResponse(upstream);
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<String> updateStatus(
            @PathVariable Long id,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
            @RequestBody String statusPayload) {

        ResponseEntity<String> upstream = restClient.patch()
                .uri("/{id}/status", id)
                .header(HttpHeaders.AUTHORIZATION, authHeader)
                .contentType(MediaType.APPLICATION_JSON)
                .body(statusPayload)
                .retrieve()
                .toEntity(String.class);

        return cleanResponse(upstream);
    }

    private ResponseEntity<String> cleanResponse(
            ResponseEntity<String> upstream) {

        ResponseEntity.BodyBuilder response =
                ResponseEntity.status(upstream.getStatusCode());

        MediaType contentType = upstream.getHeaders().getContentType();

        if (contentType != null) {
            response.contentType(contentType);
        }

        return response.body(upstream.getBody());
    }
}
