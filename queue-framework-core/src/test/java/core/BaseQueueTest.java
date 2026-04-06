package core;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class BaseQueueTest extends QueueIntegrationTestBase {

    @Test
    void canEnqueueUid() {
        TestUid testUid = new TestUid();
        insertIntoForeignTable(testUid);

        queueMaker.make(TestQueue.class).enqueueItem(testUid);
        Optional<TestUid> nextItemInQueue = queueRepository.getNextItemInQueue(QUEUE, TestUid.class);
        assertThat(nextItemInQueue).hasValue(testUid);
    }

    @Test
    void throwsQueueExceptionIfClassDoesNotHaveQueueIdentifier() {
        TestUid testUid = new TestUid();
        insertIntoForeignTable(testUid);
        assertThatThrownBy(() -> queueMaker.make(QueueWithoutQueueIdentifier.class).enqueueItem(testUid))
                .isInstanceOf(QueueFrameworkException.class)
                .hasMessage("Queue QueueWithoutQueueIdentifier does not have the QueueIdentifier annotation");
    }

    @Test
    void willNotEnqueueUidNotPresentInForeignTable() {
        TestUid testUid = new TestUid();
        assertThatThrownBy(() -> queueMaker.make(TestQueue.class).enqueueItem(testUid))
                .isInstanceOf(QueueFrameworkException.class)
                .hasMessage("Uid %s does not exist in foreign table".formatted(testUid));
    }

    @QueueIdentifier(queueName = "test_queue", queueIdentifier = "test", executor = TestQueue.StubExecutor.class)
    interface TestQueue extends BaseQueue {
        class StubExecutor implements BaseQueue.QueueExecutor.QueueTyped<TestUid> {
            @Override
            public void deque(TestUid id) {}

            @Override
            public Class<TestUid> itemType() {
                return TestUid.class;
            }
        }
    }

    interface QueueWithoutQueueIdentifier extends BaseQueue { }
}
