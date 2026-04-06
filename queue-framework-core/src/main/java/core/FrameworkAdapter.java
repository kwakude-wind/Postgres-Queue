package core;

import core.BaseQueue.QueueExecutor;

import java.util.Collection;

public interface FrameworkAdapter {

    QueueExecutor<?> getExecutor(Class<? extends QueueExecutor<?>> executorClass);
    Collection<QueueMetadata<?>> getQueueMetadata();
}
