package core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class QueueRegistryTest extends QueueIntegrationTestBase {

    private QueueRegistry registry;

    @BeforeEach
    void setUpRegistry() {
        registry = new QueueRegistry(queueRepository);
    }

    @Test
    void register_validQueue_appearsInGetAllQueues() {
        QueueIdentifier identifier = makeIdentifier(QUEUE);

        registry.register(identifier);

        assertThat(registry.getAllQueues()).contains(identifier);
    }

    @Test
    void register_duplicateQueueName_throwsQueueException() {
        QueueIdentifier identifier = makeIdentifier(QUEUE);
        registry.register(identifier);

        assertThrows(QueueFrameworkException.class, () -> registry.register(identifier));
    }

    @Test
    void register_tableDoesNotExistInDb_throwsQueueException() {
        QueueIdentifier identifier = makeIdentifier("nonexistent_queue");

        assertThrows(QueueFrameworkException.class, () -> registry.register(identifier));
    }

    @Test
    void getAllQueues_returnsUnmodifiableCollection() {
        QueueIdentifier identifier = makeIdentifier(QUEUE);
        registry.register(identifier);

        assertThrows(UnsupportedOperationException.class,
                () -> registry.getAllQueues().clear());
    }

    @QueueIdentifier(
            queueName     = "test_queue",
            queueIdentifier = "test-id",
            executor      = StubExecutor.class
    )
    private static final class AnnotationCarrier {}

    private static QueueIdentifier makeIdentifier(String queueName) {
        QueueIdentifier base = AnnotationCarrier.class.getAnnotation(QueueIdentifier.class);
        if (queueName.equals(base.queueName())) return base;

        return new QueueIdentifier() {
            public Class<? extends java.lang.annotation.Annotation> annotationType() { return QueueIdentifier.class; }
            public String queueName()       { return queueName; }
            public String queueIdentifier() { return "test-id"; }
            public Class<? extends BaseQueue.QueueExecutor<?>> executor() { return StubExecutor.class; }
            public int workers()            { return 1; }
        };
    }

    static class StubExecutor implements BaseQueue.QueueExecutor.QueueTyped<TestUid> {
        @Override public void deque(TestUid id) {}
        @Override public Class<TestUid> itemType() { return TestUid.class; }
    }
}