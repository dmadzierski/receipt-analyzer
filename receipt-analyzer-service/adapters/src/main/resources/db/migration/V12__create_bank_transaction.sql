CREATE TABLE bank_transaction
(
    id                UUID           NOT NULL,
    created_date      TIMESTAMP(6)   NOT NULL,
    modified_date     TIMESTAMP(6),
    version           BIGINT         NOT NULL DEFAULT 0,
    wallet_id         UUID           NOT NULL,
    owner_id          UUID           NOT NULL,
    transaction_date  DATE           NOT NULL,
    booking_date      DATE,
    amount            NUMERIC(14, 2) NOT NULL,
    currency          VARCHAR(3),
    account_amount    NUMERIC(14, 2),
    account_currency  VARCHAR(3),
    sender_name       VARCHAR(255),
    sender_account    VARCHAR(64),
    recipient_name    VARCHAR(255),
    recipient_account VARCHAR(64),
    description       VARCHAR(1024),
    own_transfer      BOOLEAN        NOT NULL DEFAULT FALSE,
    import_key        VARCHAR(64)    NOT NULL,
    receipt_id        UUID,
    CONSTRAINT pk_bank_transaction PRIMARY KEY (id),
    CONSTRAINT fk_bank_transaction_wallet FOREIGN KEY (wallet_id) REFERENCES wallet (id),
    CONSTRAINT fk_bank_transaction_owner FOREIGN KEY (owner_id) REFERENCES app_user (id),
    CONSTRAINT fk_bank_transaction_receipt FOREIGN KEY (receipt_id) REFERENCES receipt (id),
    CONSTRAINT uq_bank_transaction_import_key UNIQUE (wallet_id, import_key)
);

CREATE UNIQUE INDEX uq_bank_transaction_receipt ON bank_transaction (receipt_id) WHERE receipt_id IS NOT NULL;
CREATE INDEX ix_bank_transaction_wallet_date ON bank_transaction (wallet_id, transaction_date);
