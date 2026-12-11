package com.personalfinancemanagement.infrastructure.persistence;

import com.personalfinancemanagement.application.port.AccountPort;
import com.personalfinancemanagement.application.port.FinancialMovementPort;
import com.personalfinancemanagement.application.port.FinancialMovementPort.MovementPage;
import com.personalfinancemanagement.domain.movement.FinancialMovement;
import com.personalfinancemanagement.domain.movement.ExpenseType;
import com.personalfinancemanagement.domain.movement.MovementType;
import com.personalfinancemanagement.domain.movement.PaymentMethod;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Component
class AccountPersistenceAdapter implements AccountPort {
    private final UserJpaRepository users;
    private final CategoryJpaRepository categories;

    AccountPersistenceAdapter(UserJpaRepository users, CategoryJpaRepository categories) {
        this.users = users;
        this.categories = categories;
    }

    @Override
    public boolean emailExists(String email) {
        return users.existsByEmailIgnoreCase(email);
    }

    @Override
    @Transactional
    public long create(String email, String passwordHash, String displayName) {
        UserJpaEntity user = new UserJpaEntity();
        user.setEmail(email);
        user.setPasswordHash(passwordHash);
        user.setDisplayName(displayName);
        user = users.save(user);
        addDefaults(user, MovementType.INCOME, List.of("Nómina", "Trabajo adicional", "Negocios", "Inversiones", "Otros ingresos"));
        addDefaults(user, MovementType.EXPENSE, List.of("Vivienda", "Alimentación", "Supermercado", "Transporte", "Gasolina",
                "Salud", "Educación", "Restaurantes", "Entretenimiento", "Ropa", "Tecnología", "Suscripciones",
                "Servicios", "Seguros", "Viajes", "Compras", "Otros"));
        return user.getId();
    }

    private void addDefaults(UserJpaEntity user, MovementType type, List<String> names) {
        names.forEach(name -> {
            CategoryJpaEntity category = new CategoryJpaEntity();
            category.setUser(user);
            category.setName(name);
            category.setMovementType(type);
            categories.save(category);
        });
    }
}

@Component
class FinancialMovementPersistenceAdapter implements FinancialMovementPort {
    private final FinancialMovementJpaRepository movements;
    private final UserJpaRepository users;
    private final CategoryJpaRepository categories;

    FinancialMovementPersistenceAdapter(FinancialMovementJpaRepository movements, UserJpaRepository users,
                                        CategoryJpaRepository categories) {
        this.movements = movements;
        this.users = users;
        this.categories = categories;
    }

    @Override
    @Transactional
    public FinancialMovement save(FinancialMovement movement) {
        FinancialMovementJpaEntity entity = new FinancialMovementJpaEntity();
        entity.setUser(users.getReferenceById(movement.userId()));
        entity.setDescription(movement.description().trim());
        entity.setAmount(movement.amount());
        entity.setMovementType(movement.movementType());
        entity.setMovementDate(movement.movementDate());
        entity.setPaymentMethod(movement.paymentMethod());
        entity.setExpenseType(movement.expenseType());
        entity.setAntExpense(movement.antExpense());
        entity.setNotes(movement.notes());
        if (movement.categoryId() != null) {
            entity.setCategory(categories.findByIdAndUserIdAndMovementTypeAndActiveTrue(
                    movement.categoryId(), movement.userId(), movement.movementType())
                    .orElseThrow(() -> new IllegalArgumentException("La categoría seleccionada no está disponible.")));
        }
        return toDomain(movements.save(entity));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FinancialMovement> findByIdForUser(long id, long userId) {
        return movements.findByIdAndUserId(id, userId).map(this::toDomain);
    }

    @Override
    @Transactional
    public FinancialMovement updateForUser(long id, long userId, FinancialMovement movement) {
        FinancialMovementJpaEntity entity = movements.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el movimiento."));
        entity.setDescription(movement.description().trim());
        entity.setAmount(movement.amount());
        entity.setMovementDate(movement.movementDate());
        entity.setPaymentMethod(movement.paymentMethod());
        entity.setExpenseType(movement.expenseType());
        entity.setAntExpense(movement.antExpense());
        entity.setNotes(movement.notes());
        if (movement.categoryId() == null) {
            entity.setCategory(null);
        } else {
            entity.setCategory(categories.findByIdAndUserIdAndMovementTypeAndActiveTrue(
                    movement.categoryId(), userId, movement.movementType())
                    .orElseThrow(() -> new IllegalArgumentException("La categoría seleccionada no está disponible.")));
        }
        return toDomain(movements.save(entity));
    }

    @Override
    @Transactional(readOnly = true)
    public MovementPage findForUser(long userId, LocalDate from, LocalDate until, MovementType type, int page, int pageSize) {
        Page<FinancialMovementJpaEntity> result = movements.findOwned(userId, from, until, type,
                PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "movementDate")));
        return new MovementPage(result.map(this::toDomain).getContent(), result.getNumber(), result.getTotalPages(),
                result.getTotalElements(), result.isFirst(), result.isLast(), result.isEmpty());
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal totalForUser(long userId, MovementType type, LocalDate from, LocalDate until) {
        return movements.sumOwned(userId, type, from, until);
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal totalForUserByPaymentMethod(long userId, MovementType type, PaymentMethod paymentMethod,
                                                  LocalDate from, LocalDate until) {
        return movements.sumOwnedByPaymentMethod(userId, type, paymentMethod, from, until);
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal totalExpensesByClassification(long userId, ExpenseType classification, LocalDate from, LocalDate until) {
        return movements.sumExpensesByClassification(userId, classification, from, until);
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal totalAntExpenses(long userId, LocalDate from, LocalDate until) {
        return movements.sumAntExpenses(userId, from, until);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryTotal> categoryTotals(long userId, MovementType type, LocalDate from, LocalDate until) {
        return movements.aggregateByCategory(userId, type, from, until).stream()
                .map(row -> new CategoryTotal(row.getCategoryName(), row.getAmount())).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long countForUser(long userId, LocalDate from, LocalDate until) {
        return movements.countOwned(userId, from, until);
    }

    private FinancialMovement toDomain(FinancialMovementJpaEntity entity) {
        return new FinancialMovement(entity.getId(), entity.getUser().getId(),
                Optional.ofNullable(entity.getCategory()).map(CategoryJpaEntity::getId).orElse(null),
                entity.getDescription(), entity.getAmount(), entity.getMovementType(), entity.getMovementDate(),
                entity.getPaymentMethod(), entity.getExpenseType(), entity.isAntExpense(), entity.getNotes());
    }
}
