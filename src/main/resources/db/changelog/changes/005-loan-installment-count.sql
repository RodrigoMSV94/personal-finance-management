ALTER TABLE loans
    ADD COLUMN installment_count INTEGER NOT NULL DEFAULT 1 CHECK (installment_count > 0);

ALTER TABLE loans
    ALTER COLUMN installment_count DROP DEFAULT;
