-- =============================================
-- V1 : businesses
-- Every SaaS company that registers on BillFlow
-- =============================================

CREATE TABLE businesses (
    id                  BIGSERIAL PRIMARY KEY,

    -- Identity
    business_name       VARCHAR(255) NOT NULL,
    business_email      VARCHAR(255) NOT NULL UNIQUE,
    website_url         VARCHAR(255),
    business_type       VARCHAR(100),

    -- Account Status
    status              VARCHAR(30) NOT NULL DEFAULT 'PENDING_VERIFICATION',

    -- Mode (test = sandbox, false = live)
    is_test_mode        BOOLEAN NOT NULL DEFAULT TRUE,

    -- Timestamps
    created_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    verified_at         TIMESTAMP,
    suspended_at        TIMESTAMP,

    -- Soft delete
    is_deleted          BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at          TIMESTAMP,

    CONSTRAINT chk_business_status CHECK (
        status IN (
            'PENDING_VERIFICATION',
            'ACTIVE',
            'SUSPENDED',
            'CANCELLED'
        )
    )
);

CREATE INDEX idx_businesses_email  ON businesses(business_email);
CREATE INDEX idx_businesses_status ON businesses(status);