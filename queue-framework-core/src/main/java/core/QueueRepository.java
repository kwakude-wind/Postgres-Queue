package core;

import core.uid.Uid;
import org.jdbi.v3.core.Jdbi;

import java.util.Optional;

public sealed interface QueueRepository permits QueueRepositoryImpl {
    boolean queueExists(String queueName);

    <T extends Uid> void insertQueuedItem(String queueName, T queueItemUid);

    <T extends Uid> Optional<T> getNextItemInQueue(String queueName, Class<T> type);

    static QueueRepository create(Jdbi jdbi) {
        return new QueueRepositoryImpl(jdbi);
    }
}
