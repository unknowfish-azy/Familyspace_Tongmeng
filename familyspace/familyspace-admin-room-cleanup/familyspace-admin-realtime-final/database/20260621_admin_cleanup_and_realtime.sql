-- FamilySpace admin cleanup and realtime duel optimization migration.
-- Use when an existing MySQL schema has old short verification-code columns.

ALTER TABLE email_verification_code
  MODIFY COLUMN code VARCHAR(32) NOT NULL,
  MODIFY COLUMN email VARCHAR(255) NOT NULL,
  MODIFY COLUMN purpose VARCHAR(64) NOT NULL,
  MODIFY COLUMN request_ip VARCHAR(255) NULL,
  MODIFY COLUMN device_hint LONGTEXT NULL,
  MODIFY COLUMN used_at DATETIME(6) NULL;

ALTER TABLE user_account
  ADD COLUMN IF NOT EXISTS role VARCHAR(32) DEFAULT 'USER',
  ADD COLUMN IF NOT EXISTS status INT DEFAULT 1,
  ADD COLUMN IF NOT EXISTS ban_reason VARCHAR(500) NULL,
  ADD COLUMN IF NOT EXISTS muted_until DATETIME(6) NULL,
  ADD COLUMN IF NOT EXISTS banned_at DATETIME(6) NULL,
  ADD COLUMN IF NOT EXISTS email_verified BIT DEFAULT 0;
