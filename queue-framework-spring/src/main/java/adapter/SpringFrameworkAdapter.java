package adapter;

import core.*;
import jakarta.inject.Inject;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.stream.Collectors;

@Component
public class SpringFrameworkAdapter implements FrameworkAdapter {

    private final ApplicationContext ctx;

    @Inject
    public SpringFrameworkAdapter(ApplicationContext applicationContext) {
        this.ctx = applicationContext;
    }

    @Override
    public BaseQueue.QueueExecutor<?> getExecutor(Class<? extends BaseQueue.QueueExecutor<?>> executorClass) {
        return ctx.getBean(executorClass);
    }

    @Override
    public Collection<QueueMetadata<?>> getQueueMetadata() {
        return ctx.getBeansOfType(QueueMetadata.class)
                .values()
                .stream()
                .map(m -> (QueueMetadata<?>) m)
                .collect(Collectors.toUnmodifiableList());
    }
}
