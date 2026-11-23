package cl.duoc.rutaexpress.rabbitadmin.controller;

import cl.duoc.rutaexpress.rabbitadmin.dto.CreateBindingRequest;
import cl.duoc.rutaexpress.rabbitadmin.dto.CreateExchangeRequest;
import cl.duoc.rutaexpress.rabbitadmin.dto.CreateQueueRequest;
import cl.duoc.rutaexpress.rabbitadmin.service.RabbitAdminService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Validated
@RestController
@RequestMapping("/api/rabbit-admin")
public class RabbitAdminController {
    private final RabbitAdminService service;

    public RabbitAdminController(RabbitAdminService service) {
        this.service = service;
    }

    @PostMapping("/queues")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createQueue(@Valid @RequestBody CreateQueueRequest request) {
        return service.createQueue(request);
    }

    @PostMapping("/exchanges")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createExchange(@Valid @RequestBody CreateExchangeRequest request) {
        return service.createExchange(request);
    }

    @PostMapping("/bindings")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createBinding(@Valid @RequestBody CreateBindingRequest request) {
        return service.createBinding(request);
    }

    @GetMapping("/queues/{name}")
    public Map<String, Object> queueProperties(
            @PathVariable @Pattern(regexp = "^[a-zA-Z0-9._-]+$") String name) {
        return service.queueProperties(name);
    }

    @DeleteMapping("/queues/{name}")
    public Map<String, Object> deleteQueue(
            @PathVariable @Pattern(regexp = "^[a-zA-Z0-9._-]+$") String name) {
        return service.deleteQueue(name);
    }

    @DeleteMapping("/exchanges/{name}")
    public Map<String, Object> deleteExchange(
            @PathVariable @Pattern(regexp = "^[a-zA-Z0-9._-]+$") String name) {
        return service.deleteExchange(name);
    }

    @DeleteMapping("/bindings")
    public Map<String, Object> deleteBinding(@Valid @RequestBody CreateBindingRequest request) {
        return service.deleteBinding(request);
    }
}
