package core;

public class QueueFrameworkException extends RuntimeException {
    QueueFrameworkException(String message) {
        super(message);
    }

    QueueFrameworkException(String message, Throwable cause) {
        super(message, cause);
    }
}
