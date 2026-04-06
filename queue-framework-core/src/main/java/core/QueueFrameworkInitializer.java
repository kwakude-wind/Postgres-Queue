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

import static io.github.resilience4j.core.IntervalFunction.DEFAULT_INITIAL_INTERVAL;
import static io.github.resilience4j.core.IntervalFunction.DEFAULT_MULTIPLIER;

public class QueueFrameworkInitializer {

    private static final Logger LOG = LoggerFactory.getLogger(QueueFrameworkInitializer.class);
    private final FrameworkAdapter frameworkAdapter;
    private final QueueRegistry queueRegistry;
    private final QueueRepository queueRepository;
    private final List<ExecutorService> executors = new ArrayList<>();
    private final int MAX_RETRIES = 100;
    private final IntervalFunction intervalFn =
            IntervalFunction.ofExponentialBackoff(DEFAULT_INITIAL_INTERVAL, DEFAULT_MULTIPLIER);

    RetryConfig retryConfig = RetryConfig.custom()
            .maxAttempts(MAX_RETRIES)
            .intervalFunction(intervalFn)
            .build();

    public QueueFrameworkInitializer(
            FrameworkAdapter frameworkAdapter, QueueRegistry queueRegistry, QueueRepository queueRepository) {
        this.frameworkAdapter = frameworkAdapter;
        this.queueRegistry = queueRegistry;
        this.queueRepository = queueRepository;
    }

    public void start() {
        Collection<QueueMetadata<?>> queues = frameworkAdapter.getQueueMetadata();

        for (QueueMetadata<?> queue : queues) {
            QueueIdentifier queueIdentifier = queue.queueIdentifier();
            LOG.info("Preparing to register Queue [{}]", queueIdentifier.queueName());

            if (queueRegistry.containsQueue(queueIdentifier)) {
                LOG.info("Queue [{}] is already registered, skipping registering ...", queueIdentifier.queueName());
                continue;
            }

            queueRegistry.register(queueIdentifier);
            processItems(queueIdentifier);
        }
    }

    // TODO :handle this gracefully, change running status and rollback changes
    public void shutdown() {
        executors.forEach(ExecutorService::shutdownNow);
    }

    private void processItems(QueueIdentifier queueIdentifier) {
        ExecutorService executorService = Executors.newFixedThreadPool(queueIdentifier.workers());
        executors.add(executorService);

        BaseQueue.QueueExecutor<?> executor = frameworkAdapter.getExecutor(queueIdentifier.executor());
        processWithType(queueIdentifier, executor, executorService);
    }

    // TODO: need to refactor this
    private <T extends Uid> void processWithType(
            QueueIdentifier queueIdentifier,
            BaseQueue.QueueExecutor<T> executor,
            ExecutorService executorService) {

        IntervalFunction emptyQueueBackoff = IntervalFunction.ofExponentialBackoff(
                1000,
                DEFAULT_MULTIPLIER,
                30_000L);

        Retry executorRetry = Retry.of(queueIdentifier.queueName(), retryConfig);

        executorService.submit(() -> {
            int emptyPolls = 0;

            while (!Thread.currentThread().isInterrupted()) {
                Optional<T> next = queueRepository.getNextItemInQueue(
                        queueIdentifier.queueName(), executor.itemType());

                if (next.isEmpty()) {
                    long waitMs = emptyQueueBackoff.apply(++emptyPolls);
                    LOG.debug("Queue [{}] empty, backing off {}ms", queueIdentifier.queueName(), waitMs);
                    sleepQuietly(waitMs);
                    continue;
                }

                emptyPolls = 0;

                try {
                    executorRetry.executeRunnable(() -> executor.deque(next.get()));
                } catch (Exception e) {
                    LOG.error("Executor failed for queue [{}] after retries", queueIdentifier.queueName(), e);
                    //                    queueRepository.markFailed(next.get());
                }
            }
        });
    }

    private void sleepQuietly(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
