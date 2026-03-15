package core;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import core.uid.Uid;
import org.jdbi.v3.core.Jdbi;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;

@Testcontainers
abstract class QueueIntegrationTestBase {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("queue_test")
            .withUsername("test")
            .withPassword("test");

    private static HikariDataSource dataSource;

    protected Jdbi jdbi;
    protected QueueRepository queueRepository;
    protected static final String QUEUE = "test_queue";

    @BeforeAll
    static void setUpPool() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(POSTGRES.getJdbcUrl());
        config.setUsername(POSTGRES.getUsername());
        config.setPassword(POSTGRES.getPassword());
        config.setMaximumPoolSize(20);
        config.setMinimumIdle(5);
        dataSource = new HikariDataSource(config);
    }

    @AfterAll
    static void tearDownPool() {
        if (dataSource != null) dataSource.close();
    }

    @BeforeEach
    void setUpDatabase() {
        jdbi = Jdbi.create(dataSource);

        queueRepository = new QueueRepository(jdbi);

        jdbi.useHandle(handle -> {
            handle.execute("DROP TABLE IF EXISTS queue.test_queue");
            handle.execute("DROP TYPE IF EXISTS queue.item_status");
            handle.execute("DROP TABLE IF EXISTS dummy_table");
            handle.execute("DROP SCHEMA IF EXISTS queue");

            handle.execute("CREATE SCHEMA queue");

            handle.execute("""
                    CREATE TABLE dummy_table (
                        id      BIGINT  GENERATED ALWAYS AS IDENTITY,
                        uid     UUID    NOT NULL,
                        CONSTRAINT pk_dummy_table PRIMARY KEY (id),
                        CONSTRAINT uk_dummy_table UNIQUE (uid)
                    )
                    """);

            handle.execute("CREATE TYPE queue.item_status AS ENUM ('NOT_RUNNING', 'RUNNING', 'PAUSED', 'COMPLETED')");

            handle.execute("""
                    CREATE TABLE queue.test_queue (
                        id          BIGINT                      GENERATED ALWAYS AS IDENTITY,
                        uid         UUID                        NOT NULL,
                        item_status queue.item_status           NOT NULL    DEFAULT 'NOT_RUNNING',
                        added_at    TIMESTAMP WITH TIME ZONE    NOT NULL    DEFAULT CURRENT_TIMESTAMP,
                        CONSTRAINT pk_queue_id  PRIMARY KEY (id),
                        CONSTRAINT uk_queue_uid UNIQUE (uid),
                        CONSTRAINT fk_queue_uid FOREIGN KEY (uid) REFERENCES dummy_table(uid)
                    )
                    """);

            handle.execute("""
                    CREATE INDEX idx_test_queue_item_status ON queue.test_queue (item_status)
                    WHERE item_status = 'NOT_RUNNING'
                    """);
        });
    }

    protected void insertIntoForeignTable(Uid uid) {
        jdbi.useHandle(handle ->
                handle.execute("INSERT INTO dummy_table (uid) VALUES (?)", uid));
    }

    protected void insertAndEnqueueItem(String queue_name, Uid uid) {
        insertIntoForeignTable(uid);
        queueRepository.insertQueuedItem(queue_name, uid);
    }

    protected static class TestUid extends Uid {
        public TestUid(java.util.UUID value) {
            super(value);
        }

        public TestUid() {
            super(UUID.randomUUID());
        }
    }
}
