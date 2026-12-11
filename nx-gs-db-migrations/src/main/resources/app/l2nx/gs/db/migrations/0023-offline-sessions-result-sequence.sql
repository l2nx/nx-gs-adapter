--liquibase formatted sql

-- Open row: number of the next result block, written before the checkpoint is sent; closed row: the end's block. NULL reads as 1 (no backfill).
-- Marked run when the column is already there: an operator may add it by hand ahead of the host release.

--changeset nx-gs-adapter:0023-offline-sessions-result-sequence dbms:mariadb,mysql
--preconditions onFail:MARK_RAN onError:HALT
--precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'l2nx_offline_sessions' AND column_name = 'result_sequence'
ALTER TABLE l2nx_offline_sessions
    ADD COLUMN result_sequence INT NULL,
    ADD CONSTRAINT ck_l2nx_offline_sessions_result_sequence CHECK (result_sequence >= 1);

--changeset nx-gs-adapter:0024-offline-sessions-result-sequence-postgresql dbms:postgresql
--preconditions onFail:MARK_RAN onError:HALT
--precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = current_schema() AND table_name = 'l2nx_offline_sessions' AND column_name = 'result_sequence'
ALTER TABLE l2nx_offline_sessions
    ADD COLUMN result_sequence INT NULL,
    ADD CONSTRAINT ck_l2nx_offline_sessions_result_sequence CHECK (result_sequence >= 1);
