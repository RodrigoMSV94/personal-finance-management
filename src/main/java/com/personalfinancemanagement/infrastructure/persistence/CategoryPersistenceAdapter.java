package com.personalfinancemanagement.infrastructure.persistence;

import com.personalfinancemanagement.application.port.CategoryPort;
import com.personalfinancemanagement.application.port.CategoryPort.CategoryOption;
import com.personalfinancemanagement.domain.movement.MovementType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
class CategoryPersistenceAdapter implements CategoryPort {
    private final CategoryJpaRepository categories;

    CategoryPersistenceAdapter(CategoryJpaRepository categories) {
        this.categories = categories;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryOption> activeFor(long userId, MovementType type) {
        return categories.findByUserIdAndMovementTypeAndActiveTrueOrderByName(userId, type).stream()
                .map(category -> new CategoryOption(category.getId(), category.getName())).toList();
    }
}
