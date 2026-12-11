package com.personalfinancemanagement.infrastructure.persistence;

import com.personalfinancemanagement.application.port.ShoppingListPort;
import com.personalfinancemanagement.application.shopping.ShoppingListItem;
import com.personalfinancemanagement.domain.movement.ExpenseType;
import com.personalfinancemanagement.domain.movement.FinancialMovement;
import com.personalfinancemanagement.domain.movement.MovementType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Component
class ShoppingListPersistenceAdapter implements ShoppingListPort {
    private final ShoppingListJpaRepository lists;
    private final ShoppingListItemJpaRepository items;
    private final UserJpaRepository users;
    private final CategoryJpaRepository categories;
    private final FinancialMovementJpaRepository movements;

    ShoppingListPersistenceAdapter(ShoppingListJpaRepository lists, ShoppingListItemJpaRepository items,
                                   UserJpaRepository users, CategoryJpaRepository categories,
                                   FinancialMovementJpaRepository movements) {
        this.lists = lists;
        this.items = items;
        this.users = users;
        this.categories = categories;
        this.movements = movements;
    }

    @Override
    @Transactional
    public long getOrCreate(long userId, YearMonth month) {
        return lists.findByUserIdAndYearAndMonth(userId, month.getYear(), month.getMonthValue())
                .map(ShoppingListJpaEntity::getId)
                .orElseGet(() -> {
                    ShoppingListJpaEntity list = new ShoppingListJpaEntity();
                    list.setUser(users.getReferenceById(userId));
                    list.setYear(month.getYear());
                    list.setMonth(month.getMonthValue());
                    return lists.save(list).getId();
                });
    }

    @Override
    @Transactional(readOnly = true)
    public List<ShoppingListItem> itemsForUser(long userId, long listId) {
        return items.findByShoppingListIdAndShoppingListUserIdOrderById(listId, userId).stream()
                .map(this::toDomain).toList();
    }

    @Override
    @Transactional
    public ShoppingListItem saveItem(long userId, long listId, ShoppingListItem item) {
        ShoppingListJpaEntity list = lists.findById(listId)
                .filter(row -> row.getUser().getId() == userId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la lista mensual."));
        ShoppingListItemJpaEntity entity;
        if (item.id() == null) {
            entity = new ShoppingListItemJpaEntity();
            entity.setShoppingList(list);
        } else {
            entity = items.findByIdAndShoppingListIdAndShoppingListUserId(item.id(), listId, userId)
                    .orElseThrow(() -> new IllegalArgumentException("No se encontró el artículo."));
            if (entity.getMovement() != null) {
                throw new IllegalArgumentException("Este artículo ya se registró como gasto y no se puede editar.");
            }
        }
        entity.setProductName(item.name().trim());
        entity.setQuantity(item.quantity());
        entity.setUnitPrice(item.unitPrice());
        entity.setStoreName(blankToNull(item.storeName()));
        entity.setNotes(blankToNull(item.notes()));
        entity.setPurchased(item.purchased());
        ShoppingListItem saved = toDomain(items.save(entity));
        syncAggregateMovement(userId, list);
        return saved;
    }

    @Override
    @Transactional
    public List<ShoppingListItem> saveItems(long userId, long listId, List<ShoppingListItem> values) {
        return values.stream().map(item -> saveItem(userId, listId, item)).toList();
    }

    @Override
    @Transactional
    public boolean deleteItem(long userId, long itemId) {
        return items.findById(itemId)
                .filter(item -> item.getShoppingList().getUser().getId() == userId)
                .map(item -> {
                    if (item.getMovement() != null) {
                        throw new IllegalArgumentException("No puedes eliminar un artículo ya registrado como gasto.");
                    }
                    items.delete(item);
                    syncAggregateMovement(userId, item.getShoppingList());
                    return true;
                }).orElse(false);
    }

    @Override
    @Transactional
    public int registerPurchasedItems(long userId, long listId, long categoryId, LocalDate date) {
        CategoryJpaEntity category = categories.findByIdAndUserIdAndMovementTypeAndActiveTrue(
                        categoryId, userId, MovementType.EXPENSE)
                .orElseThrow(() -> new IllegalArgumentException("Selecciona una categoría de gasto válida."));
        List<ShoppingListItemJpaEntity> purchasedItems =
                items.findByShoppingListIdAndShoppingListUserIdAndPurchasedTrueAndMovementIsNull(listId, userId);
        int registered = 0;
        for (ShoppingListItemJpaEntity item : purchasedItems) {
            BigDecimal amount = toDomain(item).total();
            if (amount.signum() <= 0) {
                continue;
            }
            String notes = "Tienda: " + (item.getStoreName() == null ? "Sin especificar" : item.getStoreName());
            if (item.getNotes() != null && !item.getNotes().isBlank()) {
                notes += " · " + item.getNotes();
            }
            FinancialMovement movement = new FinancialMovement(null, userId, categoryId, item.getProductName(),
                    amount, MovementType.EXPENSE, date, null, ExpenseType.VARIABLE, false, notes);
            FinancialMovementJpaEntity movementEntity = new FinancialMovementJpaEntity();
            movementEntity.setUser(users.getReferenceById(userId));
            movementEntity.setCategory(category);
            movementEntity.setDescription(movement.description());
            movementEntity.setAmount(movement.amount());
            movementEntity.setMovementType(movement.movementType());
            movementEntity.setMovementDate(movement.movementDate());
            movementEntity.setExpenseType(movement.expenseType());
            movementEntity.setAntExpense(false);
            movementEntity.setNotes(movement.notes());
            item.setMovement(movements.save(movementEntity));
            items.save(item);
            registered++;
        }
        lists.findById(listId).ifPresent(list -> syncAggregateMovement(userId, list));
        return registered;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean includesPurchasedAsVariable(long userId, long listId) {
        return ownedList(userId, listId).isIncludePurchasedAsVariable();
    }

    @Override
    @Transactional
    public boolean setIncludePurchasedAsVariable(long userId, long listId, long categoryId,
                                                  boolean include, LocalDate date) {
        ShoppingListJpaEntity list = ownedList(userId, listId);
        if (include) {
            categories.findByIdAndUserIdAndMovementTypeAndActiveTrue(categoryId, userId, MovementType.EXPENSE)
                    .orElseThrow(() -> new IllegalArgumentException("Selecciona una categoría de gasto válida."));
        }
        list.setIncludePurchasedAsVariable(include);
        syncAggregateMovement(userId, list, categoryId, date);
        return include;
    }

    private ShoppingListJpaEntity ownedList(long userId, long listId) {
        return lists.findById(listId).filter(row -> row.getUser().getId() == userId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la lista mensual."));
    }

    private void syncAggregateMovement(long userId, ShoppingListJpaEntity list) {
        syncAggregateMovement(userId, list, null, LocalDate.of(list.getYear(), list.getMonth(), 1)
                .plusMonths(1).minusDays(1));
    }

    private void syncAggregateMovement(long userId, ShoppingListJpaEntity list, Long requestedCategoryId, LocalDate date) {
        if (!list.isIncludePurchasedAsVariable()) {
            if (list.getAggregateMovement() != null) {
                FinancialMovementJpaEntity aggregate = list.getAggregateMovement();
                list.setAggregateMovement(null);
                lists.saveAndFlush(list);
                movements.delete(aggregate);
            }
            return;
        }
        List<ShoppingListItemJpaEntity> purchasedItems =
                items.findByShoppingListIdAndShoppingListUserIdAndPurchasedTrueAndMovementIsNull(list.getId(), userId);
        BigDecimal total = purchasedItems.stream().map(this::toDomain)
                .map(ShoppingListItem::total).reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, java.math.RoundingMode.HALF_UP);
        if (total.signum() <= 0) {
            if (list.getAggregateMovement() != null) {
                FinancialMovementJpaEntity aggregate = list.getAggregateMovement();
                list.setAggregateMovement(null);
                lists.saveAndFlush(list);
                movements.delete(aggregate);
            }
            return;
        }
        CategoryJpaEntity category;
        if (requestedCategoryId != null) {
            category = categories.findByIdAndUserIdAndMovementTypeAndActiveTrue(
                            requestedCategoryId, userId, MovementType.EXPENSE)
                    .orElseThrow(() -> new IllegalArgumentException("Selecciona una categoría de gasto válida."));
        } else if (list.getAggregateMovement() != null) {
            category = list.getAggregateMovement().getCategory();
        } else {
            List<CategoryJpaEntity> options = categories.findByUserIdAndMovementTypeAndActiveTrueOrderByName(
                    userId, MovementType.EXPENSE);
            category = options.stream().filter(option -> option.getName().equalsIgnoreCase("Supermercado")
                            || option.getName().equalsIgnoreCase("Compras"))
                    .findFirst().orElseGet(() -> options.stream().findFirst()
                            .orElseThrow(() -> new IllegalArgumentException("Crea una categoría de gasto antes de activar la suma automática.")));
        }
        FinancialMovementJpaEntity movement = list.getAggregateMovement();
        if (movement == null) {
            movement = new FinancialMovementJpaEntity();
            movement.setUser(users.getReferenceById(userId));
        }
        movement.setCategory(category);
        movement.setDescription("Compras mensuales");
        movement.setAmount(total);
        movement.setMovementType(MovementType.EXPENSE);
        movement.setMovementDate(date);
        movement.setExpenseType(ExpenseType.VARIABLE);
        movement.setAntExpense(false);
        movement.setNotes("Total automático de productos comprados en la lista mensual.");
        list.setAggregateMovement(movements.save(movement));
        lists.save(list);
    }

    private ShoppingListItem toDomain(ShoppingListItemJpaEntity entity) {
        return new ShoppingListItem(entity.getId(), entity.getProductName(), entity.getQuantity(), entity.getUnitPrice(),
                entity.getStoreName(), entity.getNotes(), entity.isPurchased(),
                entity.getMovement() == null ? null : entity.getMovement().getId());
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
