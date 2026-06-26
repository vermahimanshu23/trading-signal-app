-- V1__create_signals_and_users_tables.sql
-- Schema matches exact PDF specification for signals table.
-- Users table added for optional JWT bonus feature.

-- ── Users table (for optional Spring Security + JWT bonus) ─────────────────
CREATE TABLE users (
    id          BIGSERIAL    PRIMARY KEY,
    username    VARCHAR(50)  NOT NULL UNIQUE,
    password    VARCHAR(255) NOT NULL,
    email       VARCHAR(100) NOT NULL UNIQUE,
    role        VARCHAR(20)  NOT NULL DEFAULT 'ROLE_USER',
    created_at  TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- ── Signals table (exact columns from PDF spec) ────────────────────────────
CREATE TABLE signals (
    id            BIGSERIAL       PRIMARY KEY,
    symbol        VARCHAR(20)     NOT NULL,
    direction     VARCHAR(10)     NOT NULL CHECK (direction IN ('BUY', 'SELL')),
    entry_price   NUMERIC(20, 8)  NOT NULL CHECK (entry_price > 0),
    stop_loss     NUMERIC(20, 8)  NOT NULL CHECK (stop_loss > 0),
    target_price  NUMERIC(20, 8)  NOT NULL CHECK (target_price > 0),
    entry_time    TIMESTAMP       NOT NULL,
    expiry_time   TIMESTAMP       NOT NULL,
    created_at    TIMESTAMP       NOT NULL DEFAULT NOW(),
    status        VARCHAR(20)     NOT NULL DEFAULT 'OPEN'
                      CHECK (status IN ('OPEN', 'TARGET_HIT', 'STOPLOSS_HIT', 'EXPIRED')),
    realized_roi  NUMERIC(10, 2)  -- nullable, set when signal reaches final state

    -- Constraint: expiry must be after entry (DB-level safety net)
    , CONSTRAINT chk_expiry_after_entry CHECK (expiry_time > entry_time)
);

-- Useful indexes for scheduler and filtering
CREATE INDEX idx_signals_status  ON signals(status);
CREATE INDEX idx_signals_symbol  ON signals(symbol);
CREATE INDEX idx_signals_expiry  ON signals(expiry_time);
