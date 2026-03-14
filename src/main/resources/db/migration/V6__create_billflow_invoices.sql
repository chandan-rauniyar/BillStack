-- =============================================
-- V6 : billflow_invoices
-- Invoices BillFlow generates for businesses
-- when charging them for platform usage
-- =============================================

CREATE TABLE billflow_invoices (
    id                      BIGSERIAL PRIMARY KEY,
    business_id             BIGINT NOT NULL,
    subscription_id         BIGINT NOT NULL,

    -- Invoice identity
    -- Format: INV-{year}-{seq} example: INV-2025-00001
    invoice_number          VARCHAR(50) NOT NULL UNIQUE,

    -- Amounts
    subtotal                DECIMAL(10,2) NOT NULL,
    discount_amount         DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    tax_rate                DECIMAL(5,2)  NOT NULL DEFAULT 18.00,
    tax_amount              DECIMAL(10,2) NOT NULL,
    total_amount            DECIMAL(10,2) NOT NULL,
    currency                VARCHAR(3)    NOT NULL DEFAULT 'INR',

    -- Period this invoice covers
    billing_period_start    DATE NOT NULL,
    billing_period_end      DATE NOT NULL,

    -- Status
    status                  VARCHAR(10) NOT NULL DEFAULT 'DRAFT',

    -- Type of invoice
    invoice_type            VARCHAR(20) NOT NULL DEFAULT 'SUBSCRIPTION',

    -- PDF generation
    pdf_url                 VARCHAR(500),
    pdf_generated_at        TIMESTAMP,

    -- Important dates
    issued_at               TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    due_at                  TIMESTAMP NOT NULL,
    paid_at                 TIMESTAMP,

    -- Audit timestamps
    created_at              TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_binv_business
        FOREIGN KEY (business_id)
        REFERENCES businesses(id),

    CONSTRAINT fk_binv_subscription
        FOREIGN KEY (subscription_id)
        REFERENCES billflow_subscriptions(id),

    CONSTRAINT chk_binv_status CHECK (
        status IN ('DRAFT', 'SENT', 'PAID', 'VOID')
    ),

    CONSTRAINT chk_binv_type CHECK (
        invoice_type IN ('SUBSCRIPTION', 'PRORATION', 'ONE_TIME')
    )
);

CREATE INDEX idx_binv_business_id ON billflow_invoices(business_id);
CREATE INDEX idx_binv_status      ON billflow_invoices(status);
CREATE INDEX idx_binv_issued_at   ON billflow_invoices(issued_at);