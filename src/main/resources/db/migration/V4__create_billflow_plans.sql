-- =============================================
-- V4 : billflow_plans
-- Plans BillFlow offers to businesses
-- These are YOUR plans businesses pay for
-- NOT the plans businesses create for customers
-- =============================================

CREATE TABLE billflow_plans (
    id                  BIGSERIAL PRIMARY KEY,

    -- Plan identity
    name                VARCHAR(100) NOT NULL,
    description         TEXT,

    -- Pricing
    monthly_price       DECIMAL(10,2) NOT NULL,
    yearly_price        DECIMAL(10,2),
    currency            VARCHAR(3) NOT NULL DEFAULT 'INR',

    -- Platform limits per plan
    max_customers       INT NOT NULL,
    max_api_calls_month INT NOT NULL,
    max_plans           INT NOT NULL,
    max_team_members    INT NOT NULL DEFAULT 3,

    -- Features included in this plan
    webhook_enabled     BOOLEAN NOT NULL DEFAULT TRUE,
    analytics_enabled   BOOLEAN NOT NULL DEFAULT TRUE,
    pdf_invoice_enabled BOOLEAN NOT NULL DEFAULT TRUE,

    -- Visibility
    is_active           BOOLEAN NOT NULL DEFAULT TRUE,
    is_visible          BOOLEAN NOT NULL DEFAULT TRUE,

    -- Timestamps
    created_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Seed BillFlow's own plans after creating table
INSERT INTO billflow_plans (
    name, description,
    monthly_price, yearly_price, currency,
    max_customers, max_api_calls_month, max_plans, max_team_members,
    webhook_enabled, analytics_enabled, pdf_invoice_enabled,
    is_active, is_visible
) VALUES
(
    'Starter',
    'Perfect for small SaaS products just getting started',
    999.00, 9990.00, 'INR',
    100, 10000, 5, 3,
    TRUE, FALSE, TRUE,
    TRUE, TRUE
),
(
    'Growth',
    'For growing SaaS products with more customers',
    2999.00, 29990.00, 'INR',
    1000, 100000, 20, 10,
    TRUE, TRUE, TRUE,
    TRUE, TRUE
),
(
    'Enterprise',
    'Unlimited everything for large scale products',
    9999.00, 99990.00, 'INR',
    999999, 999999, 999, 50,
    TRUE, TRUE, TRUE,
    TRUE, TRUE
);