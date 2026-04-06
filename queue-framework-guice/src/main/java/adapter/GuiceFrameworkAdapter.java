package adapter;

import com.google.inject.Injector;
import core.BaseQueue;
import core.FrameworkAdapter;
import core.QueueMetadata;
import jakarta.inject.Inject;
import java.util.Collection;
import java.util.Set;

public class GuiceFrameworkAdapter implements FrameworkAdapter {

    private final Set<QueueMetadata<?>> queues;
    private final Injector injector;

    @Inject
    public GuiceFrameworkAdapter(Set<QueueMetadata<?>> queues, Injector injector) {
        this.queues   = queues;
        this.injector = injector;
    }

    @Override
    public Collection<QueueMetadata<?>> getQueueMetadata() {
        return queues;
    }

    @Override
    public BaseQueue.QueueExecutor<?> getExecutor(
            Class<? extends BaseQueue.QueueExecutor<?>> executorClass) {
        return injector.getInstance(executorClass);
    }
}


