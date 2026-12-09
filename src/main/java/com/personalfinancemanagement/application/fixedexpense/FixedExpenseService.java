package com.personalfinancemanagement.application.fixedexpense;

import com.personalfinancemanagement.application.port.FixedExpensePort;
import com.personalfinancemanagement.domain.movement.ExpenseType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

@Service
public class FixedExpenseService {
    private final FixedExpensePort fixedExpensePort;

    public FixedExpenseService(FixedExpensePort fixedExpensePort) {
        this.fixedExpensePort = fixedExpensePort;
    }

    @Transactional(readOnly = true)
    public List<FixedExpenseTemplate> templates(long userId) {
        return fixedExpensePort.templatesForUser(userId);
    }

    @Transactional
    public FixedExpenseTemplate saveTemplate(long userId, FixedExpenseTemplate template) {
        validateType(template.expenseType());
        return fixedExpensePort.saveTemplate(userId, template);
    }

    @Transactional
    public boolean deactivateTemplate(long userId, long templateId) {
        return fixedExpensePort.deactivateTemplate(userId, templateId);
    }

    @Transactional
    public boolean deleteTemplate(long userId, long templateId) {
        return fixedExpensePort.deleteTemplate(userId, templateId);
    }

    @Transactional
    public boolean createDraftFromTemplate(long userId, long templateId, YearMonth month) {
        return fixedExpensePort.createDraftFromTemplate(userId, templateId, month);
    }

    @Transactional(readOnly = true)
    public List<FixedExpenseDraft> drafts(long userId, YearMonth month) {
        return fixedExpensePort.draftsForUser(userId, month);
    }

    @Transactional
    public int prepareDrafts(long userId, YearMonth month, ExpenseType expenseType) {
        validateType(expenseType);
        return fixedExpensePort.prepareDrafts(userId, month, expenseType);
    }

    @Transactional
    public int registerAllDrafts(long userId, YearMonth month) {
        return fixedExpensePort.registerAllDrafts(userId, month);
    }

    @Transactional
    public FixedExpenseDraft updateDraft(long userId, long draftId, FixedExpenseDraft draft) {
        validateType(draft.expenseType());
        return fixedExpensePort.updateDraft(userId, draftId, draft);
    }

    @Transactional
    public Optional<FixedExpenseDraft> confirmDraft(long userId, long draftId, FixedExpenseDraft draft) {
        validateType(draft.expenseType());
        return fixedExpensePort.confirmDraft(userId, draftId, draft);
    }

    @Transactional
    public boolean removeDraft(long userId, long draftId) {
        return fixedExpensePort.removeDraft(userId, draftId);
    }

    @Transactional
    public Optional<FixedExpenseDraft> registerDraft(long userId, long draftId) {
        return fixedExpensePort.registerDraft(userId, draftId);
    }

    private void validateType(ExpenseType type) {
        if (type != ExpenseType.FIXED && type != ExpenseType.VARIABLE) {
            throw new IllegalArgumentException("El tipo de gasto debe ser fijo o variable.");
        }
    }
}
