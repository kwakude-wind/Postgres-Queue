package core;

import core.uid.Uid;

public interface BaseQueue {

    default <T extends Uid> void enqueueItem(T itemUid) {}

    sealed interface QueueExecutor<T extends Uid> permits QueueExecutor.QueueTyped {
        void deque(T itemUid);
        Class<T> itemType();
        non-sealed interface QueueTyped<T extends Uid> extends QueueExecutor<T> {}
    }
}