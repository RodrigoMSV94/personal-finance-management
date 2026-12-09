package com.personalfinancemanagement.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FixedExpenseDraftJpaRepository extends JpaRepository<FixedExpenseDraftJpaEntity, Long> {
    List<FixedExpenseDraftJpaEntity> findByUserIdAndYearAndMonthOrderByDescription(long userId, int year, int month);

    List<FixedExpenseDraftJpaEntity> findByUserIdAndYearAndMonthAndActiveTrueOrderByDescription(long userId, int year, int month);

    Optional<FixedExpenseDraftJpaEntity> findByIdAndUserId(long id, long userId);

    List<FixedExpenseDraftJpaEntity> findByTemplateIdAndUserId(long templateId, long userId);

    boolean existsByUserIdAndTemplateIdAndYearAndMonth(long userId, long templateId, int year, int month);
}
