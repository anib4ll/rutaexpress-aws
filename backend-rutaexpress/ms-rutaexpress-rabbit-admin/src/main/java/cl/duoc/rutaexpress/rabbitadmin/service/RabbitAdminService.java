package cl.duoc.rutaexpress.rabbitadmin.service;

import cl.duoc.rutaexpress.rabbitadmin.dto.CreateBindingRequest;
import cl.duoc.rutaexpress.rabbitadmin.dto.CreateExchangeRequest;
import cl.duoc.rutaexpress.rabbitadmin.dto.CreateQueueRequest;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class RabbitAdminService {
    private final RabbitAdmin rabbitAdmin;

    public RabbitAdminService(RabbitAdmin rabbitAdmin) {
        this.rabbitAdmin = rabbitAdmin;
    }

    public Map<String, Object> createQueue(CreateQueueRequest request) {
        Queue queue = new Queue(request.name(), request.durable(), false, false);
        String declaredName = rabbitAdmin.declareQueue(queue);
        return Map.of("resource", "queue", "name", declaredName, "durable", request.durable());
    }

    public Map<String, Object> createExchange(CreateExchangeRequest request) {
        Exchange exchange = switch (request.type()) {
            case "topic" -> new TopicExchange(request.name(), request.durable(), false);
            case "fanout" -> new FanoutExchange(request.name(), request.durable(), false);
            default -> new DirectExchange(request.name(), request.durable(), false);
        };
        rabbitAdmin.declareExchange(exchange);
        return Map.of("resource", "exchange", "name", request.name(), "type", request.type(), "durable", request.durable());
    }

    public Map<String, Object> createBinding(CreateBindingRequest request) {
        Binding binding = new Binding(
                request.queue(), Binding.DestinationType.QUEUE,
                request.exchange(), request.routingKey() == null ? "" : request.routingKey(), null);
        rabbitAdmin.declareBinding(binding);
        return Map.of(
                "resource", "binding", "queue", request.queue(),
                "exchange", request.exchange(),
                "routingKey", request.routingKey() == null ? "" : request.routingKey());
    }

    public Map<String, Object> queueProperties(String name) {
        var properties = rabbitAdmin.getQueueProperties(name);
        if (properties == null) {
            throw new IllegalArgumentException("La cola no existe: " + name);
        }
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        properties.forEach((key, value) -> result.put(String.valueOf(key), value));
        return result;
    }

    public Map<String, Object> deleteQueue(String name) {
        boolean deleted = rabbitAdmin.deleteQueue(name);
        return Map.of("resource", "queue", "name", name, "deleted", deleted);
    }

    public Map<String, Object> deleteExchange(String name) {
        boolean deleted = rabbitAdmin.deleteExchange(name);
        return Map.of("resource", "exchange", "name", name, "deleted", deleted);
    }

    public Map<String, Object> deleteBinding(CreateBindingRequest request) {
        Binding binding = new Binding(
                request.queue(), Binding.DestinationType.QUEUE,
                request.exchange(), request.routingKey() == null ? "" : request.routingKey(), null);
        rabbitAdmin.removeBinding(binding);
        return Map.of(
                "resource", "binding", "queue", request.queue(),
                "exchange", request.exchange(), "deleted", true);
    }
}

