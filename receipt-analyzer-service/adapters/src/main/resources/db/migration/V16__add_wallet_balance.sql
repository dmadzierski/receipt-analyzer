ALTER TABLE wallet ADD COLUMN balance NUMERIC(14, 2) NOT NULL DEFAULT 0;

UPDATE wallet w
SET balance = t.total
FROM (SELECT wallet_id, SUM(COALESCE(account_amount, amount)) AS total FROM bank_transaction GROUP BY wallet_id) t
WHERE t.wallet_id = w.id;
