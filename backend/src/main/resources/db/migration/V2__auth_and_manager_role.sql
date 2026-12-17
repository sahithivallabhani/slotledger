-- V2__auth_and_manager_role.sql
-- Adds password_hash to users and extends role check constraint to include MANAGER.

ALTER TABLE users
    ADD COLUMN password_hash VARCHAR(255) NOT NULL DEFAULT '';

ALTER TABLE users
    ALTER COLUMN password_hash DROP DEFAULT;

ALTER TABLE users
    DROP CONSTRAINT chk_users_role;

ALTER TABLE users
    ADD CONSTRAINT chk_users_role CHECK (role IN ('USER', 'ADMIN', 'MANAGER'));
