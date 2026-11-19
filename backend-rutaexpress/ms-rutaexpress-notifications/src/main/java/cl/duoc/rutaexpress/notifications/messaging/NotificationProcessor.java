package cl.duoc.rutaexpress.notifications.messaging;

import cl.duoc.rutaexpress.notifications.model.NotificationAudit;
import cl.duoc.rutaexpress.notifications.repository.NotificationAuditRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationProcessor {

    private static final Logger log = LoggerFactory.getLogger(NotificationProcessor.class);

    private final NotificationAuditRepository auditRepository;
    private final boolean simulateFailure;

    public NotificationProcessor(
            NotificationAuditRepository auditRepository,
            @Value("${rutaexpress.notifications.simulate-failure:false}") boolean simulateFailure) {
        this.auditRepository = auditRepository;
        this.simulateFailure = simulateFailure;
    }

    @Transactional
    public synchronized boolean process(ShipmentEvent event, String source) {
        if (simulateFailure) {
            throw new IllegalStateException("Fallo controlado para comprobar retry y DLT");
        }

        if (auditRepository.existsByEventId(event.eventId())) {
            log.info(
                    "Evento duplicado omitido: source={}, eventId={}, trackingCode={}",
                    source,
                    event.eventId(),
                    event.trackingCode());
            return false;
        }

        String notificationEmail = notificationEmail(event);
        auditRepository.save(new NotificationAudit(
                event.eventId(), event.eventType(), event.shipmentId(), event.trackingCode(),
                event.previousStatus(), event.currentStatus(), notificationEmail, event.occurredAt()));

        log.info(
                "Notificacion procesada: source={}, eventType={}, trackingCode={}, status={}, email={}",
                source,
                event.eventType(),
                event.trackingCode(),
                event.currentStatus(),
                notificationEmail);
        return true;
    }

    public String notificationEmail(ShipmentEvent event) {
        return event.recipientEmail() != null && !event.recipientEmail().isBlank()
                ? event.recipientEmail()
                : event.senderEmail();
    }
}
