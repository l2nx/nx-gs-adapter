--liquibase formatted sql

--changeset nx-gs-adapter:0019-offline-sessions-trade-item-source
UPDATE l2nx_offline_sessions
SET result = REPLACE(result, '"source":"PRIVATE_STORE"', '"source":"TRADE"')
WHERE result LIKE '%"source":"PRIVATE_STORE"%';
