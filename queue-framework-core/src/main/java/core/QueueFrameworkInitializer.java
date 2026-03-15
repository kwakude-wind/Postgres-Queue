package core;

import core.uid.Uid;
import io.github.resilience4j.core.IntervalFunction;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static core.QueueValidator.getQueueIdentifier;
import static io.github.resilience4j.core.IntervalFunction.DEFAULT_INITIAL_INTERVAL;
import static io.github.resilience4j.core.IntervalFunction.DEFAULT_MULTIPLIER;

class QueueFrameworkInitializer {

    private static final Logger LOG = LoggerFactory.getLogger(QueueFrameworkInitializer.class);
    private final FrameworkAdapter frameworkAdapter;
    private final QueueRegistry queueRegistry;
    private final QueueRepository queueRepository;
    private final List<ExecutorService> executors = new ArrayList<>();
    private final int MAX_RETRIES = 100;
    private final IntervalFunction intervalFn = IntervalFunction.ofExponentialBackoff(DEFAULT_INITIAL_INTERVAL, DEFAULT_MULTIPLIER);

    RetryConfig retryConfig = RetryConfig.custom()
            .maxAttempts(MAX_RETRIES)
            .intervalFunction(intervalFn)
            .build();

    QueueFrameworkInitializer(FrameworkAdapter frameworkAdapter, QueueRegistry queueRegistry, QueueRepository queueRepository) {
        this.frameworkAdapter = frameworkAdapter;
        this.queueRegistry = queueRegistry;
        this.queueRepository = queueRepository;
    }

    void start() {
        Collection<BaseQueue> queues = frameworkAdapter.getQueues();

        for (BaseQueue queue : queues) {
            QueueIdentifier queueIdentifier = getQueueIdentifier(queue);

            LOG.info("Queue {} is being initialised", queueIdentifier.queueName());

            queueRegistry.register(queueIdentifier);
            processItems(queueIdentifier);
        }
    }

    void shutdown() {
        executors.forEach(ExecutorService::close);
    }

    private void processItems(QueueIdentifier queueIdentifier) {
        ExecutorService executorService = Executors.newFixedThreadPool(queueIdentifier.workers());
        executors.add(executorService);

        BaseQueue.QueueExecutor<?> executor = frameworkAdapter.getExecutor(queueIdentifier.executor());
        processWithType(queueIdentifier, executor, executorService);
    }

    // TODO: need to refactor this
    private <T extends Uid> void processWithType(
            QueueIdentifier queueIdentifier, BaseQueue.QueueExecutor<T> executor, ExecutorService executorService) {
        executorService.submit(() -> {
            Retry retry = Retry.of("%s".formatted(queueIdentifier.queueName()), retryConfig);
            Runnable runnable = retry.decorateRunnable(() -> {
                Optional<T> nextItemInQueue =
                        queueRepository.getNextItemInQueue(queueIdentifier.queueName(), executor.itemType());

                if (nextItemInQueue.isEmpty()) {
                    throw new QueueFrameworkException("Item not found");
                }

                nextItemInQueue.ifPresent(executor::deque);
            });

            runnable.run();
        });
    }
}
