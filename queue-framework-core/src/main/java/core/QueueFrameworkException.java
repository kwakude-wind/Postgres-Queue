package core;

import core.uid.Uid;
import org.jdbi.v3.core.JdbiException;

public class QueueFrameworkException extends RuntimeException {
    public QueueFrameworkException(String message) {
        super(message);
    }

    QueueFrameworkException(String message, Throwable cause) {
        super(message, cause);
    }

    public static QueueFrameworkException BASE_QUEUE_MUST_BE_INTERFACE(Class<? extends BaseQueue> clazz) {
        return new QueueFrameworkException(clazz.getSimpleName() + " must be an interface to be proxied");
    }

    static QueueFrameworkException INVALID_ENQUEUE_ITEM_ARGUMENT(Class<?> uidClass) {
        return new QueueFrameworkException("enqueueItem argument must be a Uid, got: " + uidClass.getSimpleName());
    }

    static <T extends Uid> QueueFrameworkException UID_DOES_NOT_EXIST_IN_REFERENCED_TABLE(T queueItemUid) {
        return new QueueFrameworkException("Uid %s does not exist in foreign table".formatted(queueItemUid));
    }

    static QueueFrameworkException GENERAL_STATEMENT_EXCEPTION(JdbiException e) {
        return new QueueFrameworkException("Issue processing statement.", e);
    }

    static QueueFrameworkException EXPECTED_ONE_ROW_TO_HAVE_BEEN_INSERTED(int actualNumberOfRowsInserted) {
        return new QueueFrameworkException("Expected only one row to have been inserted, but %s rows were inserted"
                .formatted(actualNumberOfRowsInserted));
    }
}
