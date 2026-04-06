package core;

import core.uid.Uid;
import org.jdbi.v3.core.Jdbi;
import org.jdbi.v3.core.JdbiException;
import org.jdbi.v3.core.statement.UnableToExecuteStatementException;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

final class QueueRepositoryImpl implements QueueRepository {

    private final Jdbi jdbi;

    QueueRepositoryImpl(Jdbi jdbi) {
        this.jdbi = jdbi;
    }

    private static final String SQL_QUEUE_EXISTS = """
            SELECT EXISTS (
                SELECT 1
                FROM pg_class c
                JOIN pg_namespace n ON n.oid = c.relnamespace
                WHERE n.nspname = 'queue'
                    AND c.relname = :queueName
                    AND c.relkind = 'r'
            );
        """;

    @Override
    public boolean queueExists(String queueName) {
        Map<String, Object> attributes = Map.ofEntries(Map.entry("queueName", queueName));
        Optional<Boolean> isExistingQueue =
                wrapResponse(() -> jdbi.withHandle(handle -> handle.createQuery(SQL_QUEUE_EXISTS)
                        .bindMap(attributes)
                        .mapTo(boolean.class)
                        .findOne()));

        return isExistingQueue.orElse(false);
    }

    private static final String SQL_INSERT_QUEUED_ITEM = """
            INSERT INTO queue.<queueName>
            (uid)
            VALUES (:queueItemUid)
        """;

    @Override
    public <T extends Uid> void insertQueuedItem(String queueName, T queueItemUid) {
        Map<String, Object> attributes = Map.ofEntries(Map.entry("queueItemUid", queueItemUid));

        wrapResponse((VoidAction) () -> {
            Integer rowsInserted = 0;

            try {
                rowsInserted = jdbi.withHandle(handle -> handle.createUpdate(SQL_INSERT_QUEUED_ITEM)
                        .define("queueName", queueName)
                        .bindMap(attributes)
                        .execute());

            } catch (UnableToExecuteStatementException exception) {
                System.out.println(exception.getLocalizedMessage());
                if (exception.getLocalizedMessage().contains("violates foreign key constraint")) {
                    throw QueueFrameworkException.UID_DOES_NOT_EXIST_IN_REFERENCED_TABLE(queueItemUid);
                }
            }

            if (rowsInserted != 1) {
                throw QueueFrameworkException.EXPECTED_ONE_ROW_TO_HAVE_BEEN_INSERTED(rowsInserted);
            }
        });
    }

    private static final String SQL_FETCH_NEXT_ITEM = """
            UPDATE queue.<queueName>
            SET item_status = 'RUNNING'
            WHERE uid = (
                SELECT uid
                FROM queue.<queueName>
                WHERE item_status = 'NOT_RUNNING'
                ORDER BY id ASC
                LIMIT 1
                FOR UPDATE SKIP LOCKED
            )
            RETURNING uid
        """;

    @Override
    public <T extends Uid> Optional<T> getNextItemInQueue(String queueName, Class<T> type) {
        Optional<UUID> uuidOptional =
                wrapResponse(() -> jdbi.withHandle(handle -> handle.createQuery(SQL_FETCH_NEXT_ITEM)
                        .define("queueName", queueName)
                        .mapTo(UUID.class)
                        .findFirst()));

        return uuidOptional.map(uuid -> new Uid(uuid).as(type));
    }

    <T> T wrapResponse(Action<T> action) {
        try {
            return action.execute();
        } catch (JdbiException e) {
            throw QueueFrameworkException.GENERAL_STATEMENT_EXCEPTION(e);
        }
    }

    private interface Action<T> {
        T execute();
    }

    private interface VoidAction extends Action<Void> {
        void run();

        @Override
        default Void execute() {
            run();
            return null;
        }
    }
}
