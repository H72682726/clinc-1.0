-- Enable one administrator on an existing clinic database. Safe to run again.
USE db_clinic;

CREATE TABLE IF NOT EXISTS admin_accounts (
    singleton TINYINT PRIMARY KEY DEFAULT 1 CHECK (singleton = 1),
    id INT UNIQUE,
    password_hash VARCHAR(150),
    CHECK ((id IS NULL AND password_hash IS NULL)
        OR (id IS NOT NULL AND id > 0 AND password_hash IS NOT NULL))
);

-- Upgrade the previous schema while preserving the admin ID and password hash.
SET @upgrade_admin = IF(EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'admin_accounts' AND column_name = 'setup_code'
), 'ALTER TABLE admin_accounts DROP CHECK admin_accounts_chk_2, DROP COLUMN setup_code,
    ADD CONSTRAINT admin_credentials CHECK ((id IS NULL AND password_hash IS NULL)
        OR (id IS NOT NULL AND id > 0 AND password_hash IS NOT NULL))', 'DO 0');
PREPARE upgrade_admin FROM @upgrade_admin;
EXECUTE upgrade_admin;
DEALLOCATE PREPARE upgrade_admin;

INSERT INTO admin_accounts (singleton) VALUES (1)
ON DUPLICATE KEY UPDATE singleton = 1;
