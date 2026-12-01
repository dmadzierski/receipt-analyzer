CREATE TABLE bank_transaction_category
(
    bank_transaction_id UUID NOT NULL,
    category_id         UUID NOT NULL,
    CONSTRAINT pk_bank_transaction_category PRIMARY KEY (bank_transaction_id, category_id),
    CONSTRAINT fk_bank_transaction_category_transaction FOREIGN KEY (bank_transaction_id) REFERENCES bank_transaction (id) ON DELETE CASCADE,
    CONSTRAINT fk_bank_transaction_category_category FOREIGN KEY (category_id) REFERENCES product_category (id)
);

CREATE INDEX ix_bank_transaction_category_category ON bank_transaction_category (category_id);
