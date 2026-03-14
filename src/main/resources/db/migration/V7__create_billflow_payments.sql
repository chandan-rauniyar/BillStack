-- =============================================
-- V7 : billflow_payments
-- Every payment attempt BillFlow makes
-- when charging businesses their monthly fee
-- =============================================

CREATE TABLE billflow_payments (
    id                  BIGSERIAL PRIMARY KEY,
    business_id         BIGINT NOT NULL,
    invoice_id          BIGINT NOT NULL,

    -- Amount
    amount              DECIMAL(10,2) NOT NULL,
    currency            VARCHAR(3) NOT NULL DEFAULT 'INR',

    -- Status
    status              VARCHAR(10) NOT NULL DEFAULT 'PENDING',

    -- Payment gateway details
    -- In development this will be MOCK
    -- In production this will be RAZORPAY
    gateway_name        VARCHAR(50),
    gateway_payment_id  VARCHAR(255),
    gateway_order_id    VARCHAR(255),
    gateway_signature   VARCHAR(500),

    -- Failure details
    failure_reason      VARCHAR(255),
    failure_code        VARCHAR(100),

    -- Retry tracking
    -- attempt_number starts at 1, increments on each retry
    attempt_number      INT NOT NULL DEFAULT 1,

    -- Timestamps
    initiated_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at        TIMESTAMP,

    CONSTRAINT fk_bpay_business
        FOREIGN KEY (business_id)
        REFERENCES businesses(id),

    CONSTRAINT fk_bpay_invoice
        FOREIGN KEY (invoice_id)
        REFERENCES billflow_invoices(id),

    CONSTRAINT chk_bpay_status CHECK (
        status IN ('PENDING', 'SUCCESS', 'FAILED', 'REFUNDED')
    )
);

CREATE INDEX idx_bpay_business_id ON billflow_payments(business_id);
CREATE INDEX idx_bpay_invoice_id  ON billflow_payments(invoice_id);
CREATE INDEX idx_bpay_status      ON billflow_payments(status);