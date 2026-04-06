package adapter;

import com.google.inject.*;
import com.google.inject.multibindings.Multibinder;
import core.*;
import core.BaseQueue.QueueExecutor;
import org.jdbi.v3.core.Jdbi;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class GuiceQueueAdapterModule extends AbstractModule {

    private static final Logger LOG = LoggerFactory.getLogger(GuiceQueueAdapterModule.class);
    private final List<Class<? extends BaseQueue>> queues = new ArrayList<>();
    private final List<Class<? extends QueueExecutor<?>>> queueExecutors = new ArrayList<>();

    @Provides
    @Singleton
    Jdbi provideJdbiInstance(DataSource dataSource) {
        return Jdbi.create(dataSource);
    }

    @Provides
    @Singleton
    QueueRepository provideQueueRepository(Jdbi jdbi) {
        return QueueRepository.create(jdbi);
    }

    @Provides
    @Singleton
    QueueMaker provideQueueMaker(QueueRepository queueRepository) {
        return new QueueMaker(queueRepository);
    }

    @Provides
    @Singleton
    FrameworkAdapter adapter(Set<QueueMetadata<?>> queueMetadata, Injector injector) {
        return new GuiceFrameworkAdapter(queueMetadata, injector);
    }

    @Provides
    @Singleton
    QueueRegistry provideInitializer(QueueRepository queueRepository) {
        return new QueueRegistry(queueRepository);
    }

    @Provides
    @Singleton
    QueueFrameworkInitializer provideInitializer(
            FrameworkAdapter frameworkAdapter, QueueRegistry queueRegistry, QueueRepository queueRepository) {
        return new QueueFrameworkInitializer(frameworkAdapter, queueRegistry, queueRepository);
    }

    public final GuiceQueueAdapterModule addQueue(
            Class<? extends BaseQueue> queue, Class<? extends BaseQueue.QueueExecutor<?>> executor) {
        this.queues.add(queue);
        this.queueExecutors.add(executor);
        return this;
    }

    @Override
    protected void configure() {
        if (queues.isEmpty()) {
            LOG.info("No queues configured.");
        }

        Multibinder<QueueMetadata<?>> queueBinder = Multibinder.newSetBinder(binder(), new TypeLiteral<>() {});

        queues.forEach(queue -> bindQueue(queue, queueBinder));

        if (queueExecutors.isEmpty()) {
            LOG.info("No queue executors configured.");
        }

        Multibinder<QueueExecutor<?>> queueExecutorBinder = Multibinder.newSetBinder(binder(), new TypeLiteral<>() {});
        queueExecutors.forEach(
                executors -> queueExecutorBinder.addBinding().to(executors).in(Singleton.class));
    }

    private <T extends BaseQueue> void bindQueue(Class<T> queueClass, Multibinder<QueueMetadata<?>> queueBinder) {

        QueueMetadataProvider<T> metadataProvider = new QueueMetadataProvider<>(queueClass);
        requestInjection(metadataProvider);

        queueBinder.addBinding().toProvider(metadataProvider).in(Singleton.class);

        QueueProvider<T> queueProvider = new QueueProvider<>(metadataProvider);
        bind(queueClass).toProvider(queueProvider).in(Singleton.class);
    }

    private record QueueProvider<T extends BaseQueue>(QueueMetadataProvider<T> metadataProvider)
            implements Provider<T> {

        @Override
        public T get() {
            return metadataProvider.get().queue();
        }
    }

    private static class QueueMetadataProvider<T extends BaseQueue> implements Provider<QueueMetadata<T>> {

        private final Class<T> queueClass;

        @Inject
        QueueMaker queueMaker;

        QueueMetadataProvider(Class<T> queueClass) {
            this.queueClass = queueClass;
        }

        @Override
        public QueueMetadata<T> get() {
            return new QueueMetadata<>(queueMaker.make(queueClass), queueClass.getAnnotation(QueueIdentifier.class));
        }
    }
}
