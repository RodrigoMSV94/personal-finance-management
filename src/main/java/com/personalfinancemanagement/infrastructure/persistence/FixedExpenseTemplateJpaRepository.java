package com.personalfinancemanagement.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FixedExpenseTemplateJpaRepository extends JpaRepository<FixedExpenseTemplateJpaEntity, Long> {
    List<FixedExpenseTemplateJpaEntity> findByUserIdAndActiveTrueOrderByDescription(long userId);

    List<FixedExpenseTemplateJpaEntity> findByUserIdOrderByDescription(long userId);

    Optional<FixedExpenseTemplateJpaEntity> findByIdAndUserId(long id, long userId);
}
