ALTER TABLE bank_transaction ADD COLUMN transfer_transaction_id UUID;
ALTER TABLE bank_transaction ADD COLUMN transfer_wallet_id UUID;

ALTER TABLE bank_transaction ADD CONSTRAINT fk_bank_transaction_transfer_transaction
    FOREIGN KEY (transfer_transaction_id) REFERENCES bank_transaction (id);
ALTER TABLE bank_transaction ADD CONSTRAINT fk_bank_transaction_transfer_wallet
    FOREIGN KEY (transfer_wallet_id) REFERENCES wallet (id);
CREATE UNIQUE INDEX uq_bank_transaction_transfer ON bank_transaction (transfer_transaction_id) WHERE transfer_transaction_id IS NOT NULL;
