UPDATE bank_transaction SET amount = account_amount WHERE account_amount IS NOT NULL;

ALTER TABLE bank_transaction DROP COLUMN currency;
ALTER TABLE bank_transaction DROP COLUMN account_amount;
ALTER TABLE bank_transaction DROP COLUMN account_currency;
