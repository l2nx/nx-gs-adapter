--liquibase formatted sql

-- Open row: number of the next result block, written before the checkpoint is sent; closed row: the end's block. NULL reads as 1 (no backfill).

--changeset nx-gs-adapter:0023-offline-sessions-result-sequence
ALTER TABLE l2nx_offline_sessions
    ADD COLUMN result_sequence INT NULL,
    ADD CONSTRAINT ck_l2nx_offline_sessions_result_sequence CHECK (result_sequence >= 1);
