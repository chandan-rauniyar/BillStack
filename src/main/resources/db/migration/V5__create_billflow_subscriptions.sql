-- =============================================
-- V5 : billflow_subscriptions
-- Tracks which BillFlow plan each business is on
-- One subscription per business (UNIQUE on business_id)
-- =============================================

CREATE TABLE billflow_subscriptions (
    id                      BIGSERIAL PRIMARY KEY,

    -- One subscription per business only
    business_id             BIGINT NOT NULL UNIQUE,
    billflow_plan_id        BIGINT NOT NULL,

    -- State machine status
    status                  VARCHAR(20) NOT NULL DEFAULT 'TRIAL',

    -- Trial period
    trial_start_date        DATE,
    trial_end_date          DATE,

    -- Current billing cycle
    current_period_start    DATE NOT NULL,
    current_period_end      DATE NOT NULL,
    billing_frequency       VARCHAR(10) NOT NULL DEFAULT 'MONTHLY',

    -- Cancellation
    cancel_at_period_end    BOOLEAN NOT NULL DEFAULT FALSE,
    cancelled_at            TIMESTAMP,
    cancellation_reason     TEXT,

    -- Payment failure tracking
    payment_retry_count     INT NOT NULL DEFAULT 0,
    next_retry_at           TIMESTAMP,
    grace_period_ends_at    TIMESTAMP,

    -- Lifecycle timestamps
    started_at              TIMESTAMP,
    expired_at              TIMESTAMP,

    -- Audit timestamps
    created_at              TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_bsub_business
        FOREIGN KEY (business_id)
        REFERENCES businesses(id),

    CONSTRAINT fk_bsub_plan
        FOREIGN KEY (billflow_plan_id)
        REFERENCES billflow_plans(id),

    CONSTRAINT chk_bsub_status CHECK (
        status IN (
            'TRIAL',
            'ACTIVE',
            'PAST_DUE',
            'CANCELLED',
            'EXPIRED',
            'PAUSED'
        )
    ),

    CONSTRAINT chk_bsub_frequency CHECK (
        billing_frequency IN ('MONTHLY', 'YEARLY')
    )
);

CREATE INDEX idx_bsub_status   ON billflow_subscriptions(status);
CREATE INDEX idx_bsub_trial_end ON billflow_subscriptions(trial_end_date);
CREATE INDEX idx_bsub_period_end ON billflow_subscriptions(current_period_end);