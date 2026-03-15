CREATE TABLE dummy_table (
    id                  BIGINT          GENERATED ALWAYS AS IDENTITY,
    uid                 UUID                                NOT NULL,
    CONSTRAINT pk_dummy_table PRIMARY KEY (id),
    CONSTRAINT uk_dummy_table UNIQUE (uid)
);

CREATE TYPE queue.item_status
AS ENUM('PAUSED', 'RUNNING', 'NOT_RUNNING', 'COMPLETED');

CREATE TABLE queue.test_queue (
    id                  BIGINT                  GENERATED ALWAYS AS IDENTITY,
    uid                 UUID                                NOT NULL,
    item_status         queue.item_status                   NOT NULL    DEFAULT 'NOT_RUNNING',
    added_at            TIMESTAMP WITH TIME ZONE            NOT NULL    DEFAULT CURRENT_TIMESTAMP,
    archived_at         TIMESTAMP WITH TIME ZONE,

    CONSTRAINT pk_queue_id          PRIMARY KEY (id),
    CONSTRAINT fk_queue_uid         FOREIGN KEY (uid) REFERENCES dummy_table(uid),
    CONSTRAINT ck_archived_after_created
                                    CHECK (archived_at IS NULL OR archived_at > added_at),
    CONSTRAINT ck_completed_has_archived_at
                                    CHECK (item_status != 'COMPLETED' OR archived_at IS NOT NULL)
);

CREATE INDEX idx_test_queue_item_status ON queue.test_queue(item_status);