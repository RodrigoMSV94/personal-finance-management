package com.personalfinancemanagement.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FuturePurchaseJpaRepository extends JpaRepository<FuturePurchaseJpaEntity, Long> {
    List<FuturePurchaseJpaEntity> findByUserIdAndActiveTrueOrderByPriorityDescCreatedAtDesc(long userId);

    Optional<FuturePurchaseJpaEntity> findByIdAndUserIdAndActiveTrue(long id, long userId);
}
