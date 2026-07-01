CREATE TABLE subscriptions (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID NOT NULL,
    type            VARCHAR(20) NOT NULL CHECK (type IN ('BASIC', 'PRO')),
    activation_date DATE NOT NULL,
    deactivation_date DATE,
    active          BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE INDEX idx_subscriptions_user_id ON subscriptions (user_id);
CREATE INDEX idx_subscriptions_user_active ON subscriptions (user_id, active);

CREATE UNIQUE INDEX uq_subscriptions_one_active_per_user
    ON subscriptions (user_id)
    WHERE active = TRUE;

CREATE TABLE invoices (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id             UUID NOT NULL,
    subscription_id     UUID NOT NULL REFERENCES subscriptions (id),
    billing_date        DATE NOT NULL,
    amount              NUMERIC(10, 2) NOT NULL,
    subscription_type   VARCHAR(20) NOT NULL CHECK (subscription_type IN ('BASIC', 'PRO')),
    subscription_name   VARCHAR(50) NOT NULL,
    activation_date     DATE NOT NULL,
    sent_to_broker      BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_invoices_user_id ON invoices (user_id);
CREATE INDEX idx_invoices_subscription_id ON invoices (subscription_id);
CREATE INDEX idx_invoices_billing_date ON invoices (billing_date);

CREATE UNIQUE INDEX uq_invoices_subscription_billing_date
    ON invoices (subscription_id, billing_date);
