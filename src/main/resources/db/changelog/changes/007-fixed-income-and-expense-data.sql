ALTER TABLE fixed_expense_templates
    ADD COLUMN movement_type VARCHAR(10) NOT NULL DEFAULT 'EXPENSE';

ALTER TABLE fixed_expense_drafts
    ADD COLUMN movement_type VARCHAR(10) NOT NULL DEFAULT 'EXPENSE';

ALTER TABLE fixed_expense_templates
    ALTER COLUMN expense_type DROP NOT NULL,
    DROP CONSTRAINT fixed_expense_templates_expense_type_check,
    ADD CONSTRAINT fixed_expense_templates_movement_expense_type_check
        CHECK ((movement_type = 'INCOME' AND expense_type IS NULL)
            OR (movement_type = 'EXPENSE' AND expense_type IN ('FIXED', 'VARIABLE')));

ALTER TABLE fixed_expense_drafts
    ALTER COLUMN expense_type DROP NOT NULL,
    DROP CONSTRAINT fixed_expense_drafts_expense_type_check,
    ADD CONSTRAINT fixed_expense_drafts_movement_expense_type_check
        CHECK ((movement_type = 'INCOME' AND expense_type IS NULL)
            OR (movement_type = 'EXPENSE' AND expense_type IN ('FIXED', 'VARIABLE')));
