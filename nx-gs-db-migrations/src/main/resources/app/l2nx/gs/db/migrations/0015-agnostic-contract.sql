--liquibase formatted sql

-- Class-change receipts are not converted: the tier of a stored bare class token is not known here.

--changeset nx-gs-adapter:0015-character-ids-bigint-postgresql dbms:postgresql
ALTER TABLE l2nx_offline_sessions
    ALTER COLUMN character_id TYPE BIGINT,
    ALTER COLUMN active_character_id TYPE BIGINT;
ALTER TABLE l2nx_command_receipts
    ALTER COLUMN buyer_char_id TYPE BIGINT,
    ALTER COLUMN seller_char_id TYPE BIGINT;

--changeset nx-gs-adapter:0016-character-ids-bigint-mariadb-mysql dbms:mariadb,mysql
ALTER TABLE l2nx_offline_sessions
    MODIFY character_id BIGINT NOT NULL,
    MODIFY active_character_id BIGINT NULL;
ALTER TABLE l2nx_command_receipts
    MODIFY buyer_char_id BIGINT NULL,
    MODIFY seller_char_id BIGINT NULL;

--changeset nx-gs-adapter:0017-offline-sessions-renamed-values
UPDATE l2nx_offline_sessions
SET activity = 'OFFLINE_TRADE'
WHERE activity = 'OFFLINE_PRIVATE_STORE';
UPDATE l2nx_offline_sessions
SET end_reason = CASE end_reason
    WHEN 'OFFLINE_PRIVATE_STORE' THEN 'OFFLINE'
    WHEN 'APP_TIME_UP' THEN 'TIME_UP'
    WHEN 'APP_STOPPED' THEN 'STOPPED'
    WHEN 'APP_STOPPED_BEFORE_RESTORE' THEN 'STOPPED_BEFORE_RESTORE'
    WHEN 'APP_LOGIN' THEN 'CLIENT_LOGIN'
    WHEN 'APP_OUT_OF_BAIT' THEN 'OUT_OF_BAIT'
    WHEN 'APP_BAIT_LEVEL_MISMATCH' THEN 'BAIT_LEVEL_MISMATCH'
    WHEN 'APP_NO_ROD' THEN 'NO_ROD'
    WHEN 'APP_DAILY_LIMIT' THEN 'DAILY_LIMIT'
    WHEN 'APP_INVENTORY_FULL' THEN 'INVENTORY_FULL'
    WHEN 'APP_OVERWEIGHT' THEN 'OVERWEIGHT'
    WHEN 'APP_SOLD_OUT' THEN 'SOLD_OUT'
    WHEN 'APP_INTERRUPTED' THEN 'INTERRUPTED'
    WHEN 'APP_RESTORE_FAILED' THEN 'RESTORE_FAILED'
END
WHERE end_reason IN (
    'OFFLINE_PRIVATE_STORE',
    'APP_TIME_UP',
    'APP_STOPPED',
    'APP_STOPPED_BEFORE_RESTORE',
    'APP_LOGIN',
    'APP_OUT_OF_BAIT',
    'APP_BAIT_LEVEL_MISMATCH',
    'APP_NO_ROD',
    'APP_DAILY_LIMIT',
    'APP_INVENTORY_FULL',
    'APP_OVERWEIGHT',
    'APP_SOLD_OUT',
    'APP_INTERRUPTED',
    'APP_RESTORE_FAILED'
);
UPDATE l2nx_offline_sessions
SET result = REPLACE(result, '"source":"TRADE"', '"source":"EXCHANGE"')
WHERE result LIKE '%"source":"TRADE"%';

--changeset nx-gs-adapter:0018-offline-sessions-value-checks
ALTER TABLE l2nx_offline_sessions
    ADD CONSTRAINT ck_l2nx_offline_sessions_activity
        CHECK (activity IN ('OFFLINE_FISHING', 'OFFLINE_TRADE')),
    ADD CONSTRAINT ck_l2nx_offline_sessions_end_reason
        CHECK (end_reason IN (
            'LOGOUT',
            'DISCONNECT',
            'OFFLINE',
            'SERVER_STOP',
            'BANNED',
            'KICKED',
            'STOPPED',
            'TIME_UP',
            'CLIENT_LOGIN',
            'INTERRUPTED',
            'STOPPED_BEFORE_RESTORE',
            'RESTORE_FAILED',
            'SOLD_OUT',
            'DAILY_LIMIT',
            'INVENTORY_FULL',
            'OVERWEIGHT',
            'OUT_OF_BAIT',
            'BAIT_LEVEL_MISMATCH',
            'NO_ROD'
        ));
