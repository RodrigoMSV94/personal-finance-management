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
        return toDomain(items.save(entity));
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
        return registered;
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
