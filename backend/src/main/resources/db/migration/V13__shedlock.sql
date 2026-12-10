-- Lesson 20: with two copies of the app running, both would start the nightly jobs at 2 am.
-- Before a job starts, its copy writes "mine until ..." in this table. The other copy sees the
-- row is taken and skips the job. (The table's shape is the one ShedLock expects.)
CREATE TABLE shedlock (
    name       VARCHAR(64)  NOT NULL PRIMARY KEY,
    lock_until TIMESTAMP    NOT NULL,
    locked_at  TIMESTAMP    NOT NULL,
    locked_by  VARCHAR(255) NOT NULL
);
