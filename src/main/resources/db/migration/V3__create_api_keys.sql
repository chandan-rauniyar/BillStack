-- =============================================
-- V3 : api_keys
-- Each business gets one TEST key + one LIVE key
-- These keys authenticate engine API calls
-- =============================================

CREATE TABLE api_keys (
    id              BIGSERIAL PRIMARY KEY,
    business_id     BIGINT NOT NULL,

    -- Key type: TEST for development, LIVE for production
    key_type        VARCHAR(10) NOT NULL,

    -- Full key stored hashed, prefix shown in dashboard
    -- example prefix: sk_test_ or sk_live_
    api_key         VARCHAR(255) NOT NULL UNIQUE,
    key_prefix      VARCHAR(20)  NOT NULL,

    -- Status
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,

    -- Usage tracking
    last_used_at    TIMESTAMP,
    total_requests  BIGINT NOT NULL DEFAULT 0,

    -- Timestamps
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    revoked_at      TIMESTAMP,

    CONSTRAINT fk_ak_business
        FOREIGN KEY (business_id)
        REFERENCES businesses(id),

    CONSTRAINT chk_ak_key_type CHECK (
        key_type IN ('TEST', 'LIVE')
    )
);

-- These indexes are critical for performance
-- Every engine API call does a lookup on api_key column
CREATE INDEX idx_ak_api_key     ON api_keys(api_key);
CREATE INDEX idx_ak_business_id ON api_keys(business_id);