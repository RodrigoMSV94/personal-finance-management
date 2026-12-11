package com.personalfinancemanagement.infrastructure.persistence;

import com.personalfinancemanagement.application.port.StorePort;
import com.personalfinancemanagement.application.port.StorePort.StoreOption;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Component
class StorePersistenceAdapter implements StorePort {
    private final StoreJpaRepository stores;
    private final UserJpaRepository users;

    StorePersistenceAdapter(StoreJpaRepository stores, UserJpaRepository users) {
        this.stores = stores;
        this.users = users;
    }

    @Override
    @Transactional(readOnly = true)
    public List<StoreOption> activeFor(long userId) {
        return stores.findByUserIdAndActiveTrueOrderByName(userId).stream().map(this::toOption).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByName(long userId, String name) {
        return stores.existsByUserIdAndNameIgnoreCaseAndActiveTrue(userId, name);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByNameExcept(long userId, String name, long storeId) {
        return stores.existsByUserIdAndNameIgnoreCaseAndIdNot(userId, name, storeId);
    }

    @Override
    @Transactional
    public StoreOption create(long userId, String name) {
        Optional<StoreJpaEntity> existing = stores.findByUserIdAndNameIgnoreCase(userId, name);
        if (existing.isPresent()) {
            StoreJpaEntity store = existing.get();
            store.setActive(true);
            return toOption(stores.save(store));
        }
        StoreJpaEntity store = new StoreJpaEntity();
        store.setUser(users.getReferenceById(userId));
        store.setName(name);
        store.setActive(true);
        return toOption(stores.save(store));
    }

    @Override
    @Transactional
    public Optional<StoreOption> rename(long userId, long storeId, String name) {
        return stores.findByIdAndUserId(storeId, userId).filter(StoreJpaEntity::isActive)
                .map(store -> {
                    store.setName(name);
                    return toOption(stores.save(store));
                });
    }

    @Override
    @Transactional
    public boolean deactivate(long userId, long storeId) {
        return stores.findByIdAndUserId(storeId, userId).filter(StoreJpaEntity::isActive)
                .map(store -> {
                    store.setActive(false);
                    return true;
                }).orElse(false);
    }

    private StoreOption toOption(StoreJpaEntity store) {
        return new StoreOption(store.getId(), store.getName());
    }
}
