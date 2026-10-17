package cl.duoc.rutaexpress.notifications.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.amqp.support.converter.DefaultJackson2JavaTypeMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.support.RetryTemplate;

import java.util.Map;

@Configuration
public class RabbitMessagingConfig {

    @Bean
    DirectExchange shipmentsExchange() {
        return new DirectExchange(RabbitTopology.SHIPMENTS_EXCHANGE, true, false);
    }

    @Bean
    Queue notificationsQueue() {
        return QueueBuilder.durable(RabbitTopology.NOTIFICATIONS_QUEUE)
                .deadLetterExchange(RabbitTopology.SHIPMENTS_DLX)
                .deadLetterRoutingKey(RabbitTopology.NOTIFICATIONS_DEAD_KEY)
                .build();
    }

    @Bean
    DirectExchange shipmentsDeadLetterExchange() {
        return new DirectExchange(RabbitTopology.SHIPMENTS_DLX, true, false);
    }

    @Bean
    Queue notificationsDeadLetterQueue() {
        return QueueBuilder.durable(RabbitTopology.NOTIFICATIONS_DLQ)
                .ttl(RabbitTopology.DLQ_TTL_MILLISECONDS)
                .build();
    }

    @Bean
    Binding notificationsDeadLetterBinding(
            Queue notificationsDeadLetterQueue,
            DirectExchange shipmentsDeadLetterExchange) {
        return BindingBuilder.bind(notificationsDeadLetterQueue)
                .to(shipmentsDeadLetterExchange)
                .with(RabbitTopology.NOTIFICATIONS_DEAD_KEY);
    }

    @Bean
    Binding shipmentCreatedBinding(Queue notificationsQueue, DirectExchange shipmentsExchange) {
        return BindingBuilder.bind(notificationsQueue)
                .to(shipmentsExchange)
                .with(RabbitTopology.SHIPMENT_CREATED_KEY);
    }

    @Bean
    Binding shipmentStatusChangedBinding(Queue notificationsQueue, DirectExchange shipmentsExchange) {
        return BindingBuilder.bind(notificationsQueue)
                .to(shipmentsExchange)
                .with(RabbitTopology.SHIPMENT_STATUS_CHANGED_KEY);
    }

    @Bean
    MessageConverter jsonMessageConverter() {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter();
        DefaultJackson2JavaTypeMapper typeMapper = new DefaultJackson2JavaTypeMapper();
        typeMapper.setIdClassMapping(Map.of("shipmentEvent", ShipmentEvent.class));
        converter.setJavaTypeMapper(typeMapper);
        return converter;
    }

    @Bean
    SimpleRabbitListenerContainerFactory manualAckListenerFactory(
            ConnectionFactory connectionFactory,
            MessageConverter jsonMessageConverter) {

        SimpleRabbitListenerContainerFactory factory =
                new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(jsonMessageConverter);
        factory.setPrefetchCount(1);
        factory.setAcknowledgeMode(org.springframework.amqp.core.AcknowledgeMode.MANUAL);
        return factory;
    }

    @Bean
    RetryTemplate notificationRetryTemplate() {
        return RetryTemplate.builder()
                .maxAttempts(3)
                .exponentialBackoff(1000, 2.0, 4000)
                .build();
    }
}
