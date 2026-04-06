package adapter;

import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class SpringFrameworkAdapterTest extends QueueIntegrationTestBase {

    @Test
    void canEnqueueUid() {
        TestUid testUid = new TestUid();
        insertIntoForeignTable1(testUid);

        testQueue1.enqueueItem(testUid);
        Optional<TestUid> nextItemInQueue = queueRepository.getNextItemInQueue(QUEUE_ONE, TestUid.class);
        assertThat(nextItemInQueue).hasValue(testUid);
    }

    @Test
    void canEnqueueAndDequeueUid() throws InterruptedException {
        int itemCount = 30;
        CountDownLatch latch = new CountDownLatch(itemCount);

        stubExecutor1.setLatch(latch);
        stubExecutor2.setLatch(latch);

        for (int i = 0; i < itemCount; i++) {

            TestUid testUid = new TestUid();
            int random = new Random().nextInt(0, 2);

            if (random == 0) {
                insertIntoForeignTable1(testUid);
                testQueue1.enqueueItem(testUid);

            } else {
                insertIntoForeignTable2(testUid);
                testQueue2.enqueueItem(testUid);
            }
        }

        assertTrue(
                latch.await(3, TimeUnit.SECONDS),
                "Not all items were processed within timeout %s %s"
                        .formatted(
                                stubExecutor1.getLatch().getCount(),
                                stubExecutor2.getLatch().getCount()));
    }
}
