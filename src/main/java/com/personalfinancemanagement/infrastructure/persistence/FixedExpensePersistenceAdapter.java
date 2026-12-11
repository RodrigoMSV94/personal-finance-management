package com.personalfinancemanagement.infrastructure.persistence;

import com.personalfinancemanagement.application.fixedexpense.FixedExpenseDraft;
import com.personalfinancemanagement.application.fixedexpense.FixedExpenseTemplate;
import com.personalfinancemanagement.application.port.FixedExpensePort;
import com.personalfinancemanagement.domain.movement.ExpenseType;
import com.personalfinancemanagement.domain.movement.FinancialMovement;
import com.personalfinancemanagement.domain.movement.MovementType;
import com.personalfinancemanagement.domain.movement.PaymentMethod;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

@Component
class FixedExpensePersistenceAdapter implements FixedExpensePort {
    private final FixedExpenseTemplateJpaRepository templates;
    private final FixedExpenseDraftJpaRepository drafts;
    private final CategoryJpaRepository categories;
    private final UserJpaRepository users;
    private final FinancialMovementJpaRepository movements;

    FixedExpensePersistenceAdapter(FixedExpenseTemplateJpaRepository templates, FixedExpenseDraftJpaRepository drafts,
                                   CategoryJpaRepository categories, UserJpaRepository users,
                                   FinancialMovementJpaRepository movements) {
        this.templates = templates;
        this.drafts = drafts;
        this.categories = categories;
        this.users = users;
        this.movements = movements;
    }

    @Override
    @Transactional(readOnly = true)
    public List<FixedExpenseTemplate> templatesForUser(long userId) {
        return templates.findByUserIdAndActiveTrueOrderByDescription(userId).stream().map(this::toTemplate).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<FixedExpenseTemplate> allTemplatesForUser(long userId) {
        return templates.findByUserIdOrderByDescription(userId).stream().map(this::toTemplate).toList();
    }

    @Override
    @Transactional
    public FixedExpenseTemplate saveTemplate(long userId, FixedExpenseTemplate template) {
        FixedExpenseTemplateJpaEntity entity;
        if (template.id() == null) {
            entity = new FixedExpenseTemplateJpaEntity();
            entity.setUser(users.getReferenceById(userId));
        } else {
            entity = templates.findByIdAndUserId(template.id(), userId)
                    .orElseThrow(() -> new IllegalArgumentException("No se encontró el gasto fijo."));
        }
        entity.setCategory(categoryForUser(template.categoryId(), userId, template.movementType()));
        entity.setDescription(template.description().trim());
        entity.setAmount(template.amount());
        entity.setMovementType(template.movementType());
        entity.setExpenseType(template.expenseType());
        entity.setPaymentMethod(template.paymentMethod());
        entity.setNotes(blankToNull(template.notes()));
        if (template.id() == null) {
            entity.setActive(true);
        }
        return toTemplate(templates.save(entity));
    }

    @Override
    @Transactional
    public boolean deactivateTemplate(long userId, long templateId) {
        return templates.findByIdAndUserId(templateId, userId).map(template -> {
            template.setActive(false);
            return true;
        }).orElse(false);
    }

    @Override
    @Transactional
    public boolean activateTemplate(long userId, long templateId) {
        return templates.findByIdAndUserId(templateId, userId).map(template -> {
            template.setActive(true);
            return true;
        }).orElse(false);
    }

    @Override
    @Transactional
    public boolean deleteTemplate(long userId, long templateId) {
        return templates.findByIdAndUserId(templateId, userId).map(template -> {
            for (FixedExpenseDraftJpaEntity draft : drafts.findByTemplateIdAndUserId(templateId, userId)) {
                draft.setTemplate(null);
            }
            drafts.flush();
            templates.delete(template);
            return true;
        }).orElse(false);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FixedExpenseDraft> draftsForUser(long userId, YearMonth month) {
        return drafts.findByUserIdAndYearAndMonthAndActiveTrueOrderByDescription(
                        userId, month.getYear(), month.getMonthValue())
                .stream().map(this::toDraft).toList();
    }

    @Override
    @Transactional
    public int prepareDrafts(long userId, YearMonth month, MovementType movementType, ExpenseType expenseType) {
        int created = 0;
        for (FixedExpenseTemplateJpaEntity template : templates.findByUserIdAndActiveTrueOrderByDescription(userId)) {
            if (template.getMovementType() != movementType || template.getExpenseType() != expenseType
                    || drafts.existsByUserIdAndTemplateIdAndYearAndMonth(
                            userId, template.getId(), month.getYear(), month.getMonthValue())) {
                continue;
            }
            createDraft(userId, month, template, template.getCategory(), template.getDescription(),
                    template.getAmount(), template.getMovementType(), template.getExpenseType(),
                    template.getPaymentMethod(), template.getNotes());
            created++;
        }
        return created;
    }

    @Override
    @Transactional
    public FixedExpenseDraft createDraft(long userId, YearMonth month, FixedExpenseDraft value) {
        CategoryJpaEntity category = categoryForUser(value.categoryId(), userId, value.movementType());
        FixedExpenseDraftJpaEntity draft = createDraft(userId, month, null, category, value.description(),
                value.amount(), value.movementType(), value.expenseType(), value.paymentMethod(), value.notes());
        return toDraft(draft);
    }

    @Override
    @Transactional
    public FixedExpenseDraft updateDraft(long userId, long draftId, FixedExpenseDraft value) {
        FixedExpenseDraftJpaEntity draft = drafts.findByIdAndUserId(draftId, userId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el borrador."));
        if (!draft.isActive()) {
            throw new IllegalArgumentException("Este borrador ya se quitó del mes.");
        }
        draft.setCategory(categoryForUser(value.categoryId(), userId, value.movementType()));
        draft.setDescription(value.description().trim());
        draft.setAmount(value.amount());
        draft.setMovementType(value.movementType());
        draft.setExpenseType(value.expenseType());
        draft.setPaymentMethod(value.paymentMethod());
        draft.setNotes(blankToNull(value.notes()));
        if (draft.getMovement() != null) {
            FinancialMovementJpaEntity movement = draft.getMovement();
            movement.setCategory(draft.getCategory());
            movement.setDescription(draft.getDescription());
            movement.setAmount(draft.getAmount());
            movement.setMovementType(draft.getMovementType());
            movement.setExpenseType(draft.getExpenseType());
            movement.setPaymentMethod(draft.getPaymentMethod());
            movement.setNotes(draft.getNotes());
        }
        return toDraft(drafts.save(draft));
    }

    @Override
    @Transactional
    public Optional<FixedExpenseDraft> confirmDraft(long userId, long draftId, FixedExpenseDraft value) {
        Optional<FixedExpenseDraftJpaEntity> found = drafts.findByIdAndUserId(draftId, userId);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        FixedExpenseDraftJpaEntity draft = found.get();
        if (!draft.isActive()) {
            throw new IllegalArgumentException("Este borrador ya se quitó del mes.");
        }
        if (draft.getMovement() != null) {
            throw new IllegalArgumentException("Este movimiento ya está registrado.");
        }
        draft.setCategory(categoryForUser(value.categoryId(), userId, value.movementType()));
        draft.setDescription(value.description().trim());
        draft.setAmount(value.amount());
        draft.setMovementType(value.movementType());
        draft.setExpenseType(value.expenseType());
        draft.setPaymentMethod(value.paymentMethod());
        draft.setNotes(blankToNull(value.notes()));
        return registerDraft(userId, draftId);
    }

    @Override
    @Transactional
    public boolean removeDraft(long userId, long draftId) {
        return drafts.findByIdAndUserId(draftId, userId).map(draft -> {
            if (!draft.isActive()) {
                return false;
            }
            draft.setActive(false);
            return true;
        }).orElse(false);
    }

    @Override
    @Transactional
    public int registerAllDrafts(long userId, YearMonth month) {
        List<FixedExpenseDraftJpaEntity> monthDrafts = drafts
                .findByUserIdAndYearAndMonthAndActiveTrueOrderByDescription(
                        userId, month.getYear(), month.getMonthValue());
        int registered = 0;
        for (FixedExpenseDraftJpaEntity draft : monthDrafts) {
            if (draft.getMovement() == null && draft.getAmount().signum() > 0) {
                registerDraft(userId, draft.getId());
                registered++;
            }
        }
        return registered;
    }

    @Override
    @Transactional
    public Optional<FixedExpenseDraft> registerDraft(long userId, long draftId) {
        Optional<FixedExpenseDraftJpaEntity> found = drafts.findByIdAndUserId(draftId, userId);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        FixedExpenseDraftJpaEntity draft = found.get();
        if (!draft.isActive()) {
            throw new IllegalArgumentException("Este borrador ya se quitó del mes.");
        }
        if (draft.getMovement() == null) {
            if (draft.getAmount().signum() <= 0) {
                throw new IllegalArgumentException("Un importe de 0 € no se puede registrar como movimiento.");
            }
            FinancialMovement movement = new FinancialMovement(null, userId, draft.getCategory().getId(),
                    draft.getDescription(), draft.getAmount(), draft.getMovementType(),
                    YearMonth.of(draft.getYear(), draft.getMonth()).atEndOfMonth(),
                    draft.getPaymentMethod(), draft.getExpenseType(), false, draft.getNotes());
            FinancialMovementJpaEntity entity = new FinancialMovementJpaEntity();
            entity.setUser(users.getReferenceById(userId));
            entity.setCategory(draft.getCategory());
            entity.setDescription(movement.description());
            entity.setAmount(movement.amount());
            entity.setMovementType(movement.movementType());
            entity.setMovementDate(movement.movementDate());
            entity.setPaymentMethod(movement.paymentMethod());
            entity.setExpenseType(movement.expenseType());
            entity.setAntExpense(false);
            entity.setNotes(movement.notes());
            draft.setMovement(movements.save(entity));
        }
        return Optional.of(toDraft(drafts.save(draft)));
    }

    private FixedExpenseDraftJpaEntity createDraft(long userId, YearMonth month, FixedExpenseTemplateJpaEntity template,
                                                    CategoryJpaEntity category, String description, BigDecimal amount,
                                                    MovementType movementType, ExpenseType expenseType,
                                                    PaymentMethod paymentMethod, String notes) {
        FixedExpenseDraftJpaEntity draft = new FixedExpenseDraftJpaEntity();
        draft.setUser(users.getReferenceById(userId));
        draft.setTemplate(template);
        draft.setCategory(category);
        draft.setYear(month.getYear());
        draft.setMonth(month.getMonthValue());
        draft.setDescription(description);
        draft.setAmount(amount);
        draft.setMovementType(movementType);
        draft.setExpenseType(expenseType);
        draft.setPaymentMethod(paymentMethod);
        draft.setNotes(notes);
        return drafts.save(draft);
    }

    private CategoryJpaEntity categoryForUser(long categoryId, long userId, MovementType movementType) {
        return categories.findByIdAndUserIdAndMovementTypeAndActiveTrue(categoryId, userId, movementType)
                .orElseThrow(() -> new IllegalArgumentException("Selecciona una categoría válida para este movimiento."));
    }

    private FixedExpenseTemplate toTemplate(FixedExpenseTemplateJpaEntity entity) {
        return new FixedExpenseTemplate(entity.getId(), entity.getDescription(), entity.getAmount(),
                entity.getCategory().getId(), entity.getMovementType(), entity.getExpenseType(),
                entity.getPaymentMethod(), entity.getNotes(), entity.isActive());
    }

    private FixedExpenseDraft toDraft(FixedExpenseDraftJpaEntity entity) {
        return new FixedExpenseDraft(entity.getId(), entity.getTemplate() == null ? null : entity.getTemplate().getId(),
                entity.getDescription(),
                entity.getAmount(), entity.getCategory().getId(), entity.getMovementType(), entity.getExpenseType(),
                entity.getPaymentMethod(), entity.getNotes(),
                entity.getMovement() == null ? null : entity.getMovement().getId());
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
