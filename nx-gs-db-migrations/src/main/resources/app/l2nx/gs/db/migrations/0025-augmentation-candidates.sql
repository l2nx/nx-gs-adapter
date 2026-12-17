--liquibase formatted sql

-- roll_key is the correlation_id of the roll's row in l2nx_command_receipts; times are UTC.
-- MariaDB and MySQL commit each DDL statement on their own, so the index sits inside the CREATE TABLE there.

--changeset nx-gs-adapter:0025-augmentation-candidates-table-mariadb-mysql dbms:mariadb,mysql
CREATE TABLE l2nx_augmentation_candidates (
    character_id BIGINT NOT NULL,
    item_id BIGINT NOT NULL,
    item_template_id BIGINT NOT NULL,
    life_stone_item_template_id BIGINT NOT NULL,
    previous_option1_id INT NULL,
    previous_option2_id INT NULL,
    option1_id INT NOT NULL,
    option2_id INT NULL,
    roll_key VARCHAR(36) NOT NULL,
    rolled_at DATETIME NOT NULL,
    CONSTRAINT pk_l2nx_augmentation_candidates PRIMARY KEY (character_id),
    CONSTRAINT ck_l2nx_augmentation_candidates_roll_key CHECK (roll_key <> ''),
    CONSTRAINT ck_l2nx_augmentation_candidates_previous_options
        CHECK (previous_option2_id IS NULL OR previous_option1_id IS NOT NULL),
    INDEX idx_l2nx_augmentation_candidates_rolled_at (rolled_at)
);

--changeset nx-gs-adapter:0026-augmentation-candidates-table-postgresql dbms:postgresql
CREATE TABLE l2nx_augmentation_candidates (
    character_id BIGINT NOT NULL,
    item_id BIGINT NOT NULL,
    item_template_id BIGINT NOT NULL,
    life_stone_item_template_id BIGINT NOT NULL,
    previous_option1_id INT NULL,
    previous_option2_id INT NULL,
    option1_id INT NOT NULL,
    option2_id INT NULL,
    roll_key VARCHAR(36) NOT NULL,
    rolled_at TIMESTAMP NOT NULL,
    CONSTRAINT pk_l2nx_augmentation_candidates PRIMARY KEY (character_id),
    CONSTRAINT ck_l2nx_augmentation_candidates_roll_key CHECK (roll_key <> ''),
    CONSTRAINT ck_l2nx_augmentation_candidates_previous_options
        CHECK (previous_option2_id IS NULL OR previous_option1_id IS NOT NULL)
);
CREATE INDEX idx_l2nx_augmentation_candidates_rolled_at ON l2nx_augmentation_candidates (rolled_at);
