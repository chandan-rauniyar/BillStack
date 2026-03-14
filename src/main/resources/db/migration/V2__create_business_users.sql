-- =============================================
-- V2 : business_users (UPDATED)
-- Changes from original:
--   1. business_id is now NULL allowed
--      (user saved before company details)
--   2. onboarding_completed column added
--      (tracks if user filled company form)
--   3. role default changed to OWNER
--      (first user is always owner)
-- =============================================

CREATE TABLE business_users (
                                id                      BIGSERIAL PRIMARY KEY,

    -- NULL until user completes onboarding form
    -- After onboarding → filled with business id
                                business_id             BIGINT NULL,

    -- Identity
                                full_name               VARCHAR(255) NOT NULL,
                                email                   VARCHAR(255) NOT NULL UNIQUE,

    -- NULL for OAuth users
                                password_hash           VARCHAR(255) NULL,

    -- Always OWNER for self-registered users
    -- ADMIN/DEVELOPER/FINANCE for invited team members
                                role                    VARCHAR(20) NOT NULL DEFAULT 'OWNER',

    -- FALSE until user submits company details form
                                onboarding_completed    BOOLEAN NOT NULL DEFAULT FALSE,

    -- Auth flags
                                is_active               BOOLEAN NOT NULL DEFAULT TRUE,
                                email_verified          BOOLEAN NOT NULL DEFAULT FALSE,
                                email_verify_token      VARCHAR(255),
                                email_verify_expiry     TIMESTAMP,

    -- OAuth — email is source of truth
    -- If user logs in with Google AND GitHub
    -- same row is used (matched by email)
    -- oauth_provider stores last used provider
                                oauth_provider          VARCHAR(50),
                                oauth_provider_id       VARCHAR(255),

    -- Password reset
                                reset_token             VARCHAR(255),
                                reset_token_expiry      TIMESTAMP,

                                force_password_change   BOOLEAN NOT NULL DEFAULT FALSE,
                                last_login_at           TIMESTAMP,

                                created_at              TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                updated_at              TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                CONSTRAINT fk_bu_business
                                    FOREIGN KEY (business_id)
                                        REFERENCES businesses(id),

                                CONSTRAINT chk_bu_role CHECK (
                                    role IN ('OWNER', 'ADMIN', 'DEVELOPER', 'FINANCE')
                                    ),

    -- Must have either password OR oauth provider
                                CONSTRAINT chk_bu_auth CHECK (
                                    password_hash IS NOT NULL
                                        OR oauth_provider IS NOT NULL
                                    )
);

CREATE INDEX idx_bu_business_id ON business_users(business_id);
CREATE INDEX idx_bu_email       ON business_users(email);