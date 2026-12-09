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
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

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
        entity.setCategory(categoryForUser(template.categoryId(), userId));
        entity.setDescription(template.description().trim());
        entity.setAmount(template.amount());
        entity.setExpenseType(template.expenseType());
        entity.setPaymentMethod(template.paymentMethod());
        entity.setNotes(blankToNull(template.notes()));
        entity.setActive(true);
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
    @Transactional
    public boolean createDraftFromTemplate(long userId, long templateId, YearMonth month) {
        Optional<FixedExpenseTemplateJpaEntity> found = templates.findByIdAndUserId(templateId, userId)
                .filter(FixedExpenseTemplateJpaEntity::isActive);
        if (found.isEmpty()) {
            return false;
        }
        FixedExpenseTemplateJpaEntity template = found.get();
        Optional<FixedExpenseDraftJpaEntity> existing = drafts.findByUserIdAndTemplateIdAndYearAndMonth(
                userId, templateId, month.getYear(), month.getMonthValue());
        if (existing.isPresent()) {
            FixedExpenseDraftJpaEntity draft = existing.get();
            if (draft.isActive()) {
                return false;
            }
            draft.setActive(true);
            return true;
        }
        createDraft(userId, month, template, template.getCategory(), template.getDescription(),
                template.getAmount(), template.getExpenseType(), template.getPaymentMethod(), template.getNotes());
        return true;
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
    public int prepareDrafts(long userId, YearMonth month, ExpenseType expenseType) {
        List<FixedExpenseDraftJpaEntity> previousMonth =
                drafts.findByUserIdAndYearAndMonthAndActiveTrueOrderByDescription(userId, month.minusMonths(1).getYear(),
                        month.minusMonths(1).getMonthValue());
        int created = 0;
        Set<Long> copiedTemplateIds = new HashSet<>();
        if (!previousMonth.isEmpty()) {
            for (FixedExpenseDraftJpaEntity previous : previousMonth) {
                if (previous.getTemplate() == null || !previous.getTemplate().isActive()
                        || previous.getExpenseType() != expenseType) {
                    continue;
                }
                if (drafts.existsByUserIdAndTemplateIdAndYearAndMonth(
                        userId, previous.getTemplate().getId(), month.getYear(), month.getMonthValue())) {
                    continue;
                }
                createDraft(userId, month, previous.getTemplate(), previous.getCategory(), previous.getDescription(),
                        previous.getAmount(), previous.getExpenseType(), previous.getPaymentMethod(), previous.getNotes());
                copiedTemplateIds.add(previous.getTemplate().getId());
                created++;
            }
        }
        for (FixedExpenseTemplateJpaEntity template : templates.findByUserIdAndActiveTrueOrderByDescription(userId)) {
            if (template.getExpenseType() != expenseType || copiedTemplateIds.contains(template.getId()) ||
                    drafts.existsByUserIdAndTemplateIdAndYearAndMonth(
                            userId, template.getId(), month.getYear(), month.getMonthValue())) {
                continue;
            }
            createDraft(userId, month, template, template.getCategory(), template.getDescription(),
                    template.getAmount(), template.getExpenseType(), template.getPaymentMethod(), template.getNotes());
            created++;
        }
        return created;
    }

    @Override
    @Transactional
    public FixedExpenseDraft updateDraft(long userId, long draftId, FixedExpenseDraft value) {
        FixedExpenseDraftJpaEntity draft = drafts.findByIdAndUserId(draftId, userId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el borrador."));
        if (!draft.isActive()) {
            throw new IllegalArgumentException("Este borrador ya se quitó del mes.");
        }
        draft.setCategory(categoryForUser(value.categoryId(), userId));
        draft.setDescription(value.description().trim());
        draft.setAmount(value.amount());
        draft.setExpenseType(value.expenseType());
        draft.setPaymentMethod(value.paymentMethod());
        draft.setNotes(blankToNull(value.notes()));
        if (draft.getMovement() != null) {
            FinancialMovementJpaEntity movement = draft.getMovement();
            movement.setCategory(draft.getCategory());
            movement.setDescription(draft.getDescription());
            movement.setAmount(draft.getAmount());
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
            throw new IllegalArgumentException("Este gasto ya está registrado.");
        }
        draft.setCategory(categoryForUser(value.categoryId(), userId));
        draft.setDescription(value.description().trim());
        draft.setAmount(value.amount());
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
                throw new IllegalArgumentException("Un importe de 0 € no se puede registrar como gasto.");
            }
            FinancialMovement movement = new FinancialMovement(null, userId, draft.getCategory().getId(),
                    draft.getDescription(), draft.getAmount(), MovementType.EXPENSE,
                    YearMonth.of(draft.getYear(), draft.getMonth()).atEndOfMonth(),
                    draft.getPaymentMethod(), draft.getExpenseType(), false, draft.getNotes());
            FinancialMovementJpaEntity entity = new FinancialMovementJpaEntity();
            entity.setUser(users.getReferenceById(userId));
            entity.setCategory(draft.getCategory());
            entity.setDescription(movement.description());
            entity.setAmount(movement.amount());
            entity.setMovementType(movement.movementType());
            entity.setMovementDate(movement.movementDate());
            entity.setExpenseType(movement.expenseType());
            entity.setAntExpense(false);
            entity.setNotes(movement.notes());
            draft.setMovement(movements.save(entity));
        }
        return Optional.of(toDraft(drafts.save(draft)));
    }

    private void createDraft(long userId, YearMonth month, FixedExpenseTemplateJpaEntity template,
                             CategoryJpaEntity category, String description, BigDecimal amount,
                             ExpenseType expenseType,
                             PaymentMethod paymentMethod, String notes) {
        FixedExpenseDraftJpaEntity draft = new FixedExpenseDraftJpaEntity();
        draft.setUser(users.getReferenceById(userId));
        draft.setTemplate(template);
        draft.setCategory(category);
        draft.setYear(month.getYear());
        draft.setMonth(month.getMonthValue());
        draft.setDescription(description);
        draft.setAmount(amount);
        draft.setExpenseType(expenseType);
        draft.setPaymentMethod(paymentMethod);
        draft.setNotes(notes);
        drafts.save(draft);
    }

    private CategoryJpaEntity categoryForUser(long categoryId, long userId) {
        return categories.findByIdAndUserIdAndMovementTypeAndActiveTrue(categoryId, userId, MovementType.EXPENSE)
                .orElseThrow(() -> new IllegalArgumentException("Selecciona una categoría de gasto válida."));
    }

    private FixedExpenseTemplate toTemplate(FixedExpenseTemplateJpaEntity entity) {
        return new FixedExpenseTemplate(entity.getId(), entity.getDescription(), entity.getAmount(),
                entity.getCategory().getId(), entity.getExpenseType(), entity.getPaymentMethod(), entity.getNotes());
    }

    private FixedExpenseDraft toDraft(FixedExpenseDraftJpaEntity entity) {
        return new FixedExpenseDraft(entity.getId(), entity.getTemplate() == null ? null : entity.getTemplate().getId(),
                entity.getDescription(),
                entity.getAmount(), entity.getCategory().getId(), entity.getExpenseType(),
                entity.getPaymentMethod(), entity.getNotes(),
                entity.getMovement() == null ? null : entity.getMovement().getId());
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
