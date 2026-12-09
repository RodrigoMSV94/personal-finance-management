package com.personalfinancemanagement.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ShoppingListJpaRepository extends JpaRepository<ShoppingListJpaEntity, Long> {
    Optional<ShoppingListJpaEntity> findByUserIdAndYearAndMonth(long userId, int year, int month);
}
