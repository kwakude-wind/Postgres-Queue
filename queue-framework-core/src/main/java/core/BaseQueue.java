package core;

import core.uid.Uid;

import static core.QueueValidator.getQueueIdentifier;

public abstract class BaseQueue {

    private final QueueRepository queueRepository;

    protected BaseQueue(QueueRepository queueRepository) {
        this.queueRepository = queueRepository;
    }

    public <T extends Uid> void enqueueItem(T itemUid) {
        QueueIdentifier identifier = getQueueIdentifier(this.getClass());
        queueRepository.insertQueuedItem(identifier.queueName(), itemUid);
    }

    public sealed interface QueueExecutor<T extends Uid> permits QueueExecutor.QueueTyped {
        void deque(T itemUid);

        Class<T> itemType();

        non-sealed interface QueueTyped<T extends Uid> extends QueueExecutor<T> {
        }
    }
}
