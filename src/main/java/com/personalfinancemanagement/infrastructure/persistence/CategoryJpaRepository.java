package com.personalfinancemanagement.infrastructure.persistence;

import com.personalfinancemanagement.domain.movement.MovementType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryJpaRepository extends JpaRepository<CategoryJpaEntity, Long> {
    List<CategoryJpaEntity> findByUserIdAndMovementTypeAndActiveTrueOrderByName(long userId, MovementType movementType);
    Optional<CategoryJpaEntity> findByIdAndUserIdAndMovementTypeAndActiveTrue(
            Long id, long userId, MovementType movementType);
}
