package core;

public class QueueValidator {

    static QueueIdentifier getQueueIdentifier(BaseQueue queue) {
        Class<? extends BaseQueue> queueClass = queue.getClass();
        return getQueueIdentifier(queueClass);
    }

    static QueueIdentifier getQueueIdentifier(Class<? extends BaseQueue> queueClass) {
        boolean isQueueIdentifierAnnotationPresent = queueClass.isAnnotationPresent(QueueIdentifier.class);

        if (!isQueueIdentifierAnnotationPresent) {
            throw new QueueFrameworkException("Queue %s does not have the %s annotation"
                    .formatted(queueClass.getSimpleName(), QueueIdentifier.class.getSimpleName()));
        }

        return queueClass.getDeclaredAnnotation(QueueIdentifier.class);
    }

    // TODO: validate schema, has the correct columns, foreign key etc..
    static boolean hasValidSchema(String queueName) {

        return true;
    }
}
