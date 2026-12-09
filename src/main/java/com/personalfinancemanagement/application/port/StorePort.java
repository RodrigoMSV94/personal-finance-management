package com.personalfinancemanagement.application.port;

import java.util.List;
import java.util.Optional;

public interface StorePort {
    List<StoreOption> activeFor(long userId);

    boolean existsByName(long userId, String name);

    boolean existsByNameExcept(long userId, String name, long storeId);

    StoreOption create(long userId, String name);

    Optional<StoreOption> rename(long userId, long storeId, String name);

    boolean deactivate(long userId, long storeId);

    record StoreOption(long id, String name) {}
}
