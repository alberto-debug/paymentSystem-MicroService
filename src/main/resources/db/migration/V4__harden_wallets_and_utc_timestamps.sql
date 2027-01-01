-- 1. Harden wallets: optimistic locking, currency (ISO 4217), integrity checks, multi-currency uniqueness, UTC timestamps
ALTER TABLE wallets
    ADD COLUMN version  BIGINT     NOT NULL DEFAULT 0,
    ADD COLUMN currency VARCHAR(3) NOT NULL DEFAULT 'USD';

ALTER TABLE wallets
    DROP CONSTRAINT uc_wallets_user;

ALTER TABLE wallets
    ADD CONSTRAINT uc_wallets_user_currency UNIQUE (user_id, currency),
    ADD CONSTRAINT chk_wallets_balance_non_negative CHECK (balance >= 0),
    ADD CONSTRAINT chk_wallets_currency_iso4217 CHECK (char_length(currency) = 3 AND currency = upper(currency));

ALTER TABLE wallets
    ALTER COLUMN created_at TYPE TIMESTAMP(6) WITH TIME ZONE USING created_at AT TIME ZONE 'UTC',
    ALTER COLUMN updated_at TYPE TIMESTAMP(6) WITH TIME ZONE USING updated_at AT TIME ZONE 'UTC';

-- 2. Mirror audited wallet changes in wallets_aud (Envers does NOT audit @Version by default)
ALTER TABLE wallets_aud
    ADD COLUMN currency VARCHAR(3);

ALTER TABLE wallets_aud
    ALTER COLUMN created_at TYPE TIMESTAMP(6) WITH TIME ZONE USING created_at AT TIME ZONE 'UTC',
    ALTER COLUMN updated_at TYPE TIMESTAMP(6) WITH TIME ZONE USING updated_at AT TIME ZONE 'UTC';

-- 3. Convert user timestamps to UTC (TIMESTAMPTZ)
ALTER TABLE users
    ALTER COLUMN created_at TYPE TIMESTAMP(6) WITH TIME ZONE USING created_at AT TIME ZONE 'UTC',
    ALTER COLUMN updated_at TYPE TIMESTAMP(6) WITH TIME ZONE USING updated_at AT TIME ZONE 'UTC',
    ALTER COLUMN last_login TYPE TIMESTAMP(6) WITH TIME ZONE USING last_login AT TIME ZONE 'UTC';

ALTER TABLE users_aud
    ALTER COLUMN created_at TYPE TIMESTAMP(6) WITH TIME ZONE USING created_at AT TIME ZONE 'UTC',
    ALTER COLUMN updated_at TYPE TIMESTAMP(6) WITH TIME ZONE USING updated_at AT TIME ZONE 'UTC',
    ALTER COLUMN last_login TYPE TIMESTAMP(6) WITH TIME ZONE USING last_login AT TIME ZONE 'UTC';

