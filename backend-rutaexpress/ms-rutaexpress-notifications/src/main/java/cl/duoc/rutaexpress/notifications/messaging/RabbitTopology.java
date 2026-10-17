package cl.duoc.rutaexpress.notifications.messaging;

public final class RabbitTopology {

    public static final String SHIPMENTS_EXCHANGE = "rutaexpress.shipments.exchange";
    public static final String NOTIFICATIONS_QUEUE = "rutaexpress.notifications.queue";
    public static final String SHIPMENT_CREATED_KEY = "shipment.created";
    public static final String SHIPMENT_STATUS_CHANGED_KEY = "shipment.status.changed";
    public static final String SHIPMENTS_DLX = "rutaexpress.shipments.dlx";
    public static final String NOTIFICATIONS_DLQ = "rutaexpress.notifications.dlq";
    public static final String NOTIFICATIONS_DEAD_KEY = "notification.dead";
    public static final int DLQ_TTL_MILLISECONDS = 86_400_000;

    private RabbitTopology() {
    }
}
