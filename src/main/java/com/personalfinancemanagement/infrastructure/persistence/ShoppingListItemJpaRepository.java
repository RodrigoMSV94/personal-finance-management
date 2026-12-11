package com.personalfinancemanagement.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ShoppingListItemJpaRepository extends JpaRepository<ShoppingListItemJpaEntity, Long> {
    List<ShoppingListItemJpaEntity> findByShoppingListIdAndShoppingListUserIdOrderById(long listId, long userId);

    Optional<ShoppingListItemJpaEntity> findByIdAndShoppingListIdAndShoppingListUserId(long id, long listId, long userId);

    List<ShoppingListItemJpaEntity> findByShoppingListIdAndShoppingListUserIdAndPurchasedTrueAndMovementIsNull(
            long listId, long userId);
}
