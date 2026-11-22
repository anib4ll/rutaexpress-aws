package cl.duoc.rutaexpress.kafkaadmin.exception;

public class KafkaAdminOperationException extends RuntimeException {
    public KafkaAdminOperationException(String message, Throwable cause) {
        super(message, cause);
    }
}
