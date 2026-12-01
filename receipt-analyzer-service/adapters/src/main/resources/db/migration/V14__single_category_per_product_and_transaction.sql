ALTER TABLE product ADD COLUMN category_id UUID;

UPDATE product p
SET category_id = (SELECT m.category_id
                   FROM product_category_mapping m
                            JOIN product_category c ON c.id = m.category_id
                   WHERE m.product_id = p.id
                   ORDER BY c.name
                   LIMIT 1);

ALTER TABLE product ADD CONSTRAINT fk_product_category FOREIGN KEY (category_id) REFERENCES product_category (id);
CREATE INDEX ix_product_category ON product (category_id);
DROP TABLE product_category_mapping;

ALTER TABLE bank_transaction ADD COLUMN category_id UUID;

UPDATE bank_transaction t
SET category_id = (SELECT tc.category_id
                   FROM bank_transaction_category tc
                            JOIN product_category c ON c.id = tc.category_id
                   WHERE tc.bank_transaction_id = t.id
                   ORDER BY c.name
                   LIMIT 1);

ALTER TABLE bank_transaction ADD CONSTRAINT fk_bank_transaction_category FOREIGN KEY (category_id) REFERENCES product_category (id);
CREATE INDEX ix_bank_transaction_category ON bank_transaction (category_id);
DROP TABLE bank_transaction_category;
