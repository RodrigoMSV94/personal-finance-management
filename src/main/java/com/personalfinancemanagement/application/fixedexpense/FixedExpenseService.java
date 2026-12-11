package com.personalfinancemanagement.application.fixedexpense;

import com.personalfinancemanagement.application.port.FixedExpensePort;
import com.personalfinancemanagement.domain.movement.ExpenseType;
import com.personalfinancemanagement.domain.movement.MovementType;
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

    @Transactional(readOnly = true)
    public List<FixedExpenseTemplate> allTemplates(long userId) {
        return fixedExpensePort.allTemplatesForUser(userId);
    }

    @Transactional
    public FixedExpenseTemplate saveTemplate(long userId, FixedExpenseTemplate template) {
        validateTypes(template.movementType(), template.expenseType());
        return fixedExpensePort.saveTemplate(userId, template);
    }

    @Transactional
    public boolean deactivateTemplate(long userId, long templateId) {
        return fixedExpensePort.deactivateTemplate(userId, templateId);
    }

    @Transactional
    public boolean activateTemplate(long userId, long templateId) {
        return fixedExpensePort.activateTemplate(userId, templateId);
    }

    @Transactional
    public boolean deleteTemplate(long userId, long templateId) {
        return fixedExpensePort.deleteTemplate(userId, templateId);
    }

    @Transactional(readOnly = true)
    public List<FixedExpenseDraft> drafts(long userId, YearMonth month) {
        return fixedExpensePort.draftsForUser(userId, month);
    }

    @Transactional
    public int prepareDrafts(long userId, YearMonth month, MovementType movementType, ExpenseType expenseType) {
        validateTypes(movementType, expenseType);
        return fixedExpensePort.prepareDrafts(userId, month, movementType, expenseType);
    }

    @Transactional
    public FixedExpenseDraft createDraft(long userId, YearMonth month, FixedExpenseDraft draft) {
        validateTypes(draft.movementType(), draft.expenseType());
        return fixedExpensePort.createDraft(userId, month, draft);
    }

    @Transactional
    public int registerAllDrafts(long userId, YearMonth month) {
        return fixedExpensePort.registerAllDrafts(userId, month);
    }

    @Transactional
    public FixedExpenseDraft updateDraft(long userId, long draftId, FixedExpenseDraft draft) {
        validateTypes(draft.movementType(), draft.expenseType());
        return fixedExpensePort.updateDraft(userId, draftId, draft);
    }

    @Transactional
    public Optional<FixedExpenseDraft> confirmDraft(long userId, long draftId, FixedExpenseDraft draft) {
        validateTypes(draft.movementType(), draft.expenseType());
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

    private void validateTypes(MovementType movementType, ExpenseType expenseType) {
        if (movementType == MovementType.INCOME && expenseType == null) {
            return;
        }
        if (movementType == MovementType.EXPENSE
                && (expenseType == ExpenseType.FIXED || expenseType == ExpenseType.VARIABLE)) {
            return;
        }
        throw new IllegalArgumentException("Selecciona un tipo de ingreso o un tipo de gasto válido.");
    }
}
