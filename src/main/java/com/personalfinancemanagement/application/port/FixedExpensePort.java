package com.personalfinancemanagement.application.port;

import com.personalfinancemanagement.application.fixedexpense.FixedExpenseDraft;
import com.personalfinancemanagement.application.fixedexpense.FixedExpenseTemplate;
import com.personalfinancemanagement.domain.movement.ExpenseType;
import com.personalfinancemanagement.domain.movement.MovementType;

import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

public interface FixedExpensePort {
    List<FixedExpenseTemplate> templatesForUser(long userId);

    List<FixedExpenseTemplate> allTemplatesForUser(long userId);

    FixedExpenseTemplate saveTemplate(long userId, FixedExpenseTemplate template);

    boolean deactivateTemplate(long userId, long templateId);

    boolean activateTemplate(long userId, long templateId);

    boolean deleteTemplate(long userId, long templateId);

    List<FixedExpenseDraft> draftsForUser(long userId, YearMonth month);

    int prepareDrafts(long userId, YearMonth month, MovementType movementType, ExpenseType expenseType);

    FixedExpenseDraft createDraft(long userId, YearMonth month, FixedExpenseDraft draft);

    int registerAllDrafts(long userId, YearMonth month);

    FixedExpenseDraft updateDraft(long userId, long draftId, FixedExpenseDraft draft);

    Optional<FixedExpenseDraft> confirmDraft(long userId, long draftId, FixedExpenseDraft draft);

    boolean removeDraft(long userId, long draftId);

    Optional<FixedExpenseDraft> registerDraft(long userId, long draftId);
}
