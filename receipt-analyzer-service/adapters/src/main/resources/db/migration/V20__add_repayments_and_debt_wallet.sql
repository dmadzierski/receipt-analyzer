ALTER TABLE debt ADD COLUMN wallet_id UUID;
UPDATE debt d SET wallet_id = t.wallet_id FROM bank_transaction t WHERE t.id = d.transaction_id;
ALTER TABLE debt ALTER COLUMN wallet_id SET NOT NULL;
ALTER TABLE debt ADD CONSTRAINT fk_debt_wallet FOREIGN KEY (wallet_id) REFERENCES wallet (id);
CREATE INDEX ix_debt_wallet ON debt (wallet_id);

CREATE TABLE repayment
(
    id             UUID           NOT NULL,
    created_date   TIMESTAMP(6)   NOT NULL,
    modified_date  TIMESTAMP(6),
    version        BIGINT         NOT NULL DEFAULT 0,
    owner_id       UUID           NOT NULL,
    wallet_id      UUID           NOT NULL,
    person_id      UUID           NOT NULL,
    repayment_date DATE           NOT NULL,
    amount         NUMERIC(14, 2) NOT NULL,
    kind           VARCHAR(20)    NOT NULL,
    description    VARCHAR(255),
    category_id    UUID,
    transaction_id UUID,
    CONSTRAINT pk_repayment PRIMARY KEY (id),
    CONSTRAINT fk_repayment_owner FOREIGN KEY (owner_id) REFERENCES app_user (id),
    CONSTRAINT fk_repayment_wallet FOREIGN KEY (wallet_id) REFERENCES wallet (id),
    CONSTRAINT fk_repayment_person FOREIGN KEY (person_id) REFERENCES person (id),
    CONSTRAINT fk_repayment_category FOREIGN KEY (category_id) REFERENCES product_category (id),
    CONSTRAINT fk_repayment_transaction FOREIGN KEY (transaction_id) REFERENCES bank_transaction (id),
    CONSTRAINT ck_repayment_amount CHECK (amount > 0)
);

CREATE UNIQUE INDEX uq_repayment_transaction ON repayment (transaction_id) WHERE transaction_id IS NOT NULL;
CREATE INDEX ix_repayment_wallet ON repayment (wallet_id);
CREATE INDEX ix_repayment_person ON repayment (person_id);

CREATE TABLE repayment_allocation
(
    repayment_id UUID           NOT NULL,
    debt_id      UUID           NOT NULL,
    amount       NUMERIC(14, 2) NOT NULL,
    CONSTRAINT pk_repayment_allocation PRIMARY KEY (repayment_id, debt_id),
    CONSTRAINT fk_repayment_allocation_repayment FOREIGN KEY (repayment_id) REFERENCES repayment (id) ON DELETE CASCADE,
    CONSTRAINT fk_repayment_allocation_debt FOREIGN KEY (debt_id) REFERENCES debt (id),
    CONSTRAINT ck_repayment_allocation_amount CHECK (amount > 0)
);

CREATE INDEX ix_repayment_allocation_debt ON repayment_allocation (debt_id);

CREATE TEMP TABLE returned_debt AS
SELECT gen_random_uuid() AS repayment_id, d.id AS debt_id, d.owner_id, d.wallet_id, d.person_id, d.returned_amount
FROM debt d
WHERE d.returned_amount > 0;

INSERT INTO repayment (id, created_date, owner_id, wallet_id, person_id, repayment_date, amount, kind, description)
SELECT repayment_id, now(), owner_id, wallet_id, person_id, CURRENT_DATE, returned_amount, 'OTHER', 'Returned before repayments were recorded'
FROM returned_debt;

INSERT INTO repayment_allocation (repayment_id, debt_id, amount)
SELECT repayment_id, debt_id, returned_amount FROM returned_debt;

DROP TABLE returned_debt;

ALTER TABLE debt DROP CONSTRAINT ck_debt_amounts;
ALTER TABLE debt DROP COLUMN returned_amount;
ALTER TABLE debt ADD CONSTRAINT ck_debt_amount CHECK (amount > 0);
