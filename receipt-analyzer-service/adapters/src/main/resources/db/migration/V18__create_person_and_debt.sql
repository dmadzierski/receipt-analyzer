CREATE TABLE person
(
    id            UUID         NOT NULL,
    created_date  TIMESTAMP(6) NOT NULL,
    modified_date TIMESTAMP(6),
    version       BIGINT       NOT NULL DEFAULT 0,
    owner_id      UUID         NOT NULL,
    name          VARCHAR(100) NOT NULL,
    CONSTRAINT pk_person PRIMARY KEY (id),
    CONSTRAINT fk_person_owner FOREIGN KEY (owner_id) REFERENCES app_user (id)
);

CREATE UNIQUE INDEX uq_person_owner_name ON person (owner_id, LOWER(name));

CREATE TABLE debt
(
    id              UUID           NOT NULL,
    created_date    TIMESTAMP(6)   NOT NULL,
    modified_date   TIMESTAMP(6),
    version         BIGINT         NOT NULL DEFAULT 0,
    owner_id        UUID           NOT NULL,
    person_id       UUID           NOT NULL,
    transaction_id  UUID           NOT NULL,
    amount          NUMERIC(14, 2) NOT NULL,
    returned_amount NUMERIC(14, 2) NOT NULL DEFAULT 0,
    CONSTRAINT pk_debt PRIMARY KEY (id),
    CONSTRAINT fk_debt_owner FOREIGN KEY (owner_id) REFERENCES app_user (id),
    CONSTRAINT fk_debt_person FOREIGN KEY (person_id) REFERENCES person (id),
    CONSTRAINT fk_debt_transaction FOREIGN KEY (transaction_id) REFERENCES bank_transaction (id),
    CONSTRAINT ck_debt_amounts CHECK (amount > 0 AND returned_amount >= 0 AND returned_amount <= amount)
);

CREATE INDEX ix_debt_transaction ON debt (transaction_id);
CREATE INDEX ix_debt_person ON debt (person_id);
