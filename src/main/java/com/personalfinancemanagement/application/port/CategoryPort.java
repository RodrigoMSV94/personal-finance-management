package com.personalfinancemanagement.application.port;

import com.personalfinancemanagement.domain.movement.MovementType;

import java.util.List;

public interface CategoryPort {
    List<CategoryOption> activeFor(long userId, MovementType type);

    record CategoryOption(long id, String name) {}
}
