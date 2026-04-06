package core;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static core.QueueValidator.hasValidSchema;

public class QueueRegistry {

    private static final Logger LOG = LoggerFactory.getLogger(QueueRegistry.class);
    private static final int MAX_WORKER_THREADS = 100;
    private final Map<String, QueueIdentifier> queueNameToIdentifier;
    private final QueueRepository queueRepository;

    public QueueRegistry(QueueRepository queueRepository) {
        this.queueRepository = queueRepository;
        this.queueNameToIdentifier = new HashMap<>();
    }

    boolean containsQueue(QueueIdentifier identifier) {
        return queueNameToIdentifier.containsValue(identifier)
                || queueNameToIdentifier.values().stream()
                        .anyMatch(registeredIdentifier ->
                                registeredIdentifier.queueName().equals(identifier.queueName()) ||
                                registeredIdentifier.queueIdentifier().equals(identifier.queueIdentifier()));
    }

    // TODO: refactor exceptions

    void register(QueueIdentifier queueIdentifier) {
        String queueName = queueIdentifier.queueName();
        boolean queueExists = queueRepository.queueExists(queueName);

        if (!queueExists) {
            throw new QueueFrameworkException("Queue [%s] does not exist".formatted(queueName));
        }

        if (queueNameToIdentifier.containsKey(queueName)) {
            throw new QueueFrameworkException(
                    "Cannot register multiple queue's with the same queue name [%s]".formatted(queueName));
        }

        // TODO :move this into a configuration object that is injected using the adapter
        if (queueIdentifier.workers() > MAX_WORKER_THREADS) {
            throw new QueueFrameworkException(
                    "A queue [%s] must not have more than %s workers".formatted(queueName, queueIdentifier.workers()));
        }

        boolean executorExists = getAllQueues().stream()
                .map(QueueIdentifier::executor)
                .anyMatch(existingExecutor -> existingExecutor.equals(queueIdentifier.executor()));

        if (executorExists) {
            throw new QueueFrameworkException(
                    "Queue executor %s cannot be registered more than once".formatted(queueIdentifier.executor()));
        }

        if (!hasValidSchema(queueIdentifier.queueName())) {
            throw new QueueFrameworkException("Queue %s schema is invalid, please check the reference schema.");
        }

        LOG.info(
                "Queue {} registered, with executor {}",
                queueIdentifier.queueName(),
                queueIdentifier.executor().getSimpleName());

        queueNameToIdentifier.put(queueIdentifier.queueName(), queueIdentifier);
    }

    public Collection<QueueIdentifier> getAllQueues() {
        return Collections.unmodifiableCollection(queueNameToIdentifier.values());
    }
}
