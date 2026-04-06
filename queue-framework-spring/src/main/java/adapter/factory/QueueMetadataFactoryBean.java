package adapter.factory;

import core.BaseQueue;
import core.QueueIdentifier;
import core.QueueMetadata;
import org.springframework.beans.factory.FactoryBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;

public class QueueMetadataFactoryBean<T extends BaseQueue>
        implements FactoryBean<QueueMetadata<T>>, ApplicationContextAware {

    private final Class<T> queueClass;
    private ApplicationContext ctx;

    public QueueMetadataFactoryBean(Class<T> queueClass) {
        this.queueClass = queueClass;
    }

    @Override
    public void setApplicationContext(ApplicationContext ctx) {
        this.ctx = ctx;
    }

    @Override
    public QueueMetadata<T> getObject() {
        T queue = ctx.getBean(queueClass);
        return new QueueMetadata<>(queue, queueClass.getAnnotation(QueueIdentifier.class));
    }

    @SuppressWarnings("unchecked")
    @Override
    public Class<QueueMetadata<T>> getObjectType() {
        return (Class<QueueMetadata<T>>) (Class<?>) QueueMetadata.class;
    }

    @Override
    public boolean isSingleton() { return true; }
}
