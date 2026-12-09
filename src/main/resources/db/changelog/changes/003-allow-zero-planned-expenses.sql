ALTER TABLE fixed_expense_templates DROP CONSTRAINT fixed_expense_templates_amount_check;
ALTER TABLE fixed_expense_templates
    ADD CONSTRAINT fixed_expense_templates_amount_check CHECK (amount >= 0);

ALTER TABLE fixed_expense_drafts DROP CONSTRAINT fixed_expense_drafts_amount_check;
ALTER TABLE fixed_expense_drafts
    ADD CONSTRAINT fixed_expense_drafts_amount_check CHECK (amount >= 0);
