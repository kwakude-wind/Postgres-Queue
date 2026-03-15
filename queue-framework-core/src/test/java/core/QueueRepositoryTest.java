package core;

import core.types.ExecutionStatus;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static core.types.ExecutionStatus.NOT_RUNNING;
import static core.types.ExecutionStatus.RUNNING;
import static org.assertj.core.api.Assertions.assertThat;

class QueueRepositoryTest extends QueueIntegrationTestBase {

    @Test
    void insert_persistsItemWithNotRunningStatus() {
        TestUid id = new TestUid();
        insertAndEnqueueItem(QUEUE, id);

        ExecutionStatus status = jdbi.withHandle(
                handle -> handle.createQuery("SELECT item_status::text FROM queue.test_queue WHERE uid = :uid")
                        .bind("uid", id)
                        .mapTo(ExecutionStatus.class)
                        .one());

        assertThat(status).isEqualTo(NOT_RUNNING);
    }

    @Test
    void insert_multipleItems_allPersisted() {
        TestUid first = new TestUid();
        TestUid second = new TestUid();
        TestUid third = new TestUid();

        insertAndEnqueueItem(QUEUE, first);
        insertAndEnqueueItem(QUEUE, second);
        insertAndEnqueueItem(QUEUE, third);

        int count = jdbi.withHandle(handle -> handle.createQuery("SELECT COUNT(*) FROM queue.test_queue")
                .mapTo(Integer.class)
                .one());

        assertThat(count).isEqualTo(3);
    }

    @Test
    void getNextItemInQueue_returnsOldestItem_byAddedAt() {
        TestUid first = new TestUid();
        TestUid second = new TestUid();

        insertAndEnqueueItem(QUEUE, first);
        insertAndEnqueueItem(QUEUE, second);

        Optional<TestUid> nextItemInQueue = queueRepository.getNextItemInQueue(QUEUE, TestUid.class);

        assertThat(nextItemInQueue).hasValue(first);
    }

    @Test
    void getNextItemInQueue_emptyQueue_returnsEmpty() {
        Optional<TestUid> nextItem = queueRepository.getNextItemInQueue(QUEUE, TestUid.class);
        assertThat(nextItem.isEmpty());
    }

    @Test
    void getNextItemInQueue_setsStatusToRunning() {
        TestUid id = new TestUid();
        insertAndEnqueueItem(QUEUE, id);

        queueRepository.getNextItemInQueue(QUEUE, TestUid.class);

        ExecutionStatus status = jdbi.withHandle(
                handle -> handle.createQuery("SELECT item_status FROM queue.test_queue WHERE uid = :uid")
                        .bind("uid", id)
                        .mapTo(ExecutionStatus.class)
                        .one());

        assertThat(status).isEqualTo(RUNNING);
    }

    @Test
    void getNextItemInQueue_skipsAlreadyRunningItems() {
        TestUid firstItem = new TestUid();
        TestUid secondItem = new TestUid();

        insertAndEnqueueItem(QUEUE, firstItem);
        insertAndEnqueueItem(QUEUE, secondItem);

        Optional<TestUid> firstClaimedItem = queueRepository.getNextItemInQueue(QUEUE, TestUid.class);
        Optional<TestUid> secondClaimedItem = queueRepository.getNextItemInQueue(QUEUE, TestUid.class);

        assertThat(firstClaimedItem).hasValue(firstItem);
        assertThat(secondClaimedItem).hasValue(secondItem).isNotEqualTo(firstClaimedItem.orElseThrow());
    }

    @Test
    void getNextItemInQueue_concurrentWorkers_eachItemClaimedExactlyOnce() throws InterruptedException {
        int itemCount = 20;
        for (int i = 0; i < itemCount; i++) {
            TestUid id = new TestUid();
            insertAndEnqueueItem(QUEUE, id);
        }

        java.util.Set<String> claimedItems = java.util.Collections.synchronizedSet(new java.util.HashSet<>());
        java.util.List<Thread> workers = new java.util.ArrayList<>();

        for (int w = 0; w < 5; w++) {
            workers.add(Thread.ofVirtual().start(() -> {
                Optional<TestUid> next;
                while ((next = queueRepository.getNextItemInQueue(QUEUE, TestUid.class)).isPresent()) {
                    claimedItems.add(next.get().toString());
                }
            }));
        }

        for (Thread worker : workers) worker.join();

        assertThat(claimedItems).hasSize(itemCount);
    }

    @Test
    void queueExists_existingTable_returnsTrue() {
        assertThat(queueRepository.queueExists(QUEUE)).isTrue();
    }

    @Test
    void queueExists_missingTable_returnsFalse() {
        assertThat(queueRepository.queueExists("no_such_queue")).isFalse();
    }
}
