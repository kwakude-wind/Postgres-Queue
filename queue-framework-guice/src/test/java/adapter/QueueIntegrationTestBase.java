package adapter;

import com.google.inject.Guice;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import core.BaseQueue;
import core.QueueFrameworkInitializer;
import core.QueueIdentifier;
import core.QueueRepository;
import core.uid.Uid;
import org.jdbi.v3.core.Jdbi;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import javax.sql.DataSource;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;

@Testcontainers
abstract class QueueIntegrationTestBase {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");
    private static HikariDataSource dataSource;

    @Inject
    protected Jdbi jdbi;

    @Inject
    protected QueueRepository queueRepository;

    @Inject
    protected QueueFrameworkInitializer queueFrameworkInitializer;

    @Inject
    protected TestQueue1 testQueue1;

    @Inject
    protected TestQueue2 testQueue2;

    @Inject
    protected TestQueue1.StubExecutor1 stubExecutor1;

    @Inject
    protected TestQueue2.StubExecutor2 stubExecutor2;

    protected static final String QUEUE_ONE = "test_queue_one";
    protected static final String QUEUE_TWO = "test_queue_two";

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
        Guice.createInjector(
                        new GuiceQueueAdapterModule()
                                .addQueue(TestQueue1.class, TestQueue1.StubExecutor1.class)
                                .addQueue(TestQueue2.class, TestQueue2.StubExecutor2.class),
                        binder -> binder.bind(DataSource.class).toInstance(dataSource))
                .injectMembers(this);

        jdbi.useHandle(handle -> {
            handle.execute("DROP TABLE IF EXISTS queue.test_queue_one");
            handle.execute("DROP TABLE IF EXISTS queue.test_queue_two");

            handle.execute("DROP TYPE IF EXISTS queue.item_status");

            handle.execute("DROP TABLE IF EXISTS dummy_table_one");
            handle.execute("DROP TABLE IF EXISTS dummy_table_two");
            handle.execute("DROP SCHEMA IF EXISTS queue");

            handle.execute("CREATE SCHEMA queue");

            handle.execute("""
                CREATE TABLE dummy_table_one (
                    id      BIGINT  GENERATED ALWAYS AS IDENTITY,
                    uid     UUID    NOT NULL,
                    CONSTRAINT pk_dummy_table_one PRIMARY KEY (id),
                    CONSTRAINT uk_dummy_table_one UNIQUE (uid)
                )
                """);

            handle.execute("""
                CREATE TABLE dummy_table_two (
                    id      BIGINT  GENERATED ALWAYS AS IDENTITY,
                    uid     UUID    NOT NULL,
                    CONSTRAINT pk_dummy_table_two PRIMARY KEY (id),
                    CONSTRAINT uk_dummy_table_two UNIQUE (uid)
                )
                """);

            handle.execute("CREATE TYPE queue.item_status AS ENUM ('NOT_RUNNING', 'RUNNING', 'PAUSED', 'COMPLETED')");

            handle.execute("""
                CREATE TABLE queue.test_queue_one (
                    id          BIGINT                      GENERATED ALWAYS AS IDENTITY,
                    uid         UUID                        NOT NULL,
                    item_status queue.item_status           NOT NULL    DEFAULT 'NOT_RUNNING',
                    added_at    TIMESTAMP WITH TIME ZONE    NOT NULL    DEFAULT CURRENT_TIMESTAMP,
                    CONSTRAINT pk_queue_id_one  PRIMARY KEY (id),
                    CONSTRAINT uk_queue_uid_one UNIQUE (uid),
                    CONSTRAINT fk_queue_uid_one FOREIGN KEY (uid) REFERENCES dummy_table_one(uid)
                )
                """);

            handle.execute("""
                CREATE INDEX idx_test_queue_one_item_status ON queue.test_queue_one (item_status)
                WHERE item_status = 'NOT_RUNNING'
                """);

            handle.execute("""
                CREATE TABLE queue.test_queue_two (
                    id          BIGINT                      GENERATED ALWAYS AS IDENTITY,
                    uid         UUID                        NOT NULL,
                    item_status queue.item_status           NOT NULL    DEFAULT 'NOT_RUNNING',
                    added_at    TIMESTAMP WITH TIME ZONE    NOT NULL    DEFAULT CURRENT_TIMESTAMP,
                    CONSTRAINT pk_queue_id_two  PRIMARY KEY (id),
                    CONSTRAINT uk_queue_uid_two UNIQUE (uid),
                    CONSTRAINT fk_queue_uid_two FOREIGN KEY (uid) REFERENCES dummy_table_two(uid)
                )
                """);

            handle.execute("""
                CREATE INDEX idx_test_queue_two_item_status ON queue.test_queue_two (item_status)
                WHERE item_status = 'NOT_RUNNING'
                """);
        });

        queueFrameworkInitializer.start();
    }

    protected void insertIntoForeignTable1(Uid uid) {
        jdbi.useHandle(handle -> handle.execute("INSERT INTO dummy_table_one (uid) VALUES (?)", uid));
    }

    protected void insertIntoForeignTable2(Uid uid) {
        jdbi.useHandle(handle -> handle.execute("INSERT INTO dummy_table_two (uid) VALUES (?)", uid));
    }

    protected static class TestUid extends Uid {
        public TestUid(UUID value) {
            super(value);
        }

        public TestUid() {
            super(UUID.randomUUID());
        }
    }

    @QueueIdentifier(queueName = "test_queue_one", queueIdentifier = "test1", executor = TestQueue1.StubExecutor1.class)
    interface TestQueue1 extends BaseQueue {

        @Singleton
        class StubExecutor1 implements BaseQueue.QueueExecutor.QueueTyped<TestUid> {

            private final Logger LOG = LoggerFactory.getLogger(StubExecutor1.class);

            private CountDownLatch latch;

            void setLatch(CountDownLatch latch) {
                this.latch = latch;
            }

            @Override
            public void deque(TestUid uid) {
                if (latch != null) latch.countDown();
            }

            public CountDownLatch getLatch() {
                return latch;
            }

            @Override
            public Class<TestUid> itemType() {
                return TestUid.class;
            }
        }
    }

    @QueueIdentifier(queueName = "test_queue_two", queueIdentifier = "test2", executor = TestQueue2.StubExecutor2.class)
    interface TestQueue2 extends BaseQueue {

        @Singleton
        class StubExecutor2 implements BaseQueue.QueueExecutor.QueueTyped<TestUid> {

            private final Logger LOG = LoggerFactory.getLogger(StubExecutor2.class);

            private CountDownLatch latch;

            void setLatch(CountDownLatch latch) {
                this.latch = latch;
            }

            @Override
            public void deque(TestUid uid) {
                if (latch != null) latch.countDown();
            }

            public CountDownLatch getLatch() {
                return latch;
            }

            @Override
            public Class<TestUid> itemType() {
                return TestUid.class;
            }
        }
    }
}
