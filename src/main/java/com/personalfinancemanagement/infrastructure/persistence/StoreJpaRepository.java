package com.personalfinancemanagement.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StoreJpaRepository extends JpaRepository<StoreJpaEntity, Long> {
    List<StoreJpaEntity> findByUserIdAndActiveTrueOrderByName(long userId);

    boolean existsByUserIdAndNameIgnoreCaseAndActiveTrue(long userId, String name);

    boolean existsByUserIdAndNameIgnoreCaseAndIdNot(long userId, String name, long id);

    Optional<StoreJpaEntity> findByUserIdAndNameIgnoreCase(long userId, String name);

    Optional<StoreJpaEntity> findByIdAndUserId(long id, long userId);
}
