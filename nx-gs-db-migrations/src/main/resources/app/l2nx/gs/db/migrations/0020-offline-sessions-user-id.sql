--liquibase formatted sql

--changeset nx-gs-adapter:0020-offline-sessions-user-id
ALTER TABLE l2nx_offline_sessions RENAME COLUMN master_account_id TO user_id;

--changeset nx-gs-adapter:0021-offline-sessions-user-indexes-postgresql dbms:postgresql
ALTER INDEX idx_l2nx_offline_sessions_master_ended RENAME TO idx_l2nx_offline_sessions_user_ended;
ALTER INDEX idx_l2nx_offline_sessions_master_activity_started
    RENAME TO idx_l2nx_offline_sessions_user_activity_started;

--changeset nx-gs-adapter:0022-offline-sessions-user-indexes-mariadb-mysql dbms:mariadb,mysql
ALTER TABLE l2nx_offline_sessions
    RENAME INDEX idx_l2nx_offline_sessions_master_ended TO idx_l2nx_offline_sessions_user_ended,
    RENAME INDEX idx_l2nx_offline_sessions_master_activity_started TO idx_l2nx_offline_sessions_user_activity_started;
