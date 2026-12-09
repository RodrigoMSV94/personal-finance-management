package com.personalfinancemanagement.application.store;

import com.personalfinancemanagement.application.port.StorePort;
import com.personalfinancemanagement.application.port.StorePort.StoreOption;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class StoreService {
    private final StorePort storePort;

    public StoreService(StorePort storePort) {
        this.storePort = storePort;
    }

    @Transactional(readOnly = true)
    public List<StoreOption> activeFor(long userId) {
        return storePort.activeFor(userId);
    }

    @Transactional
    public StoreOption create(long userId, String name) {
        String normalized = validateName(name);
        ensureUnique(userId, normalized);
        return storePort.create(userId, normalized);
    }

    @Transactional
    public Optional<StoreOption> rename(long userId, long storeId, String name) {
        String normalized = validateName(name);
        if (storePort.existsByNameExcept(userId, normalized, storeId)) {
            throw new IllegalArgumentException("Ya tienes otra tienda con ese nombre.");
        }
        return storePort.rename(userId, storeId, normalized);
    }

    @Transactional
    public boolean deactivate(long userId, long storeId) {
        return storePort.deactivate(userId, storeId);
    }

    private String validateName(String name) {
        if (name == null || name.isBlank() || name.trim().length() > 120) {
            throw new IllegalArgumentException("El nombre de la tienda debe tener entre 1 y 120 caracteres.");
        }
        return name.trim();
    }

    private void ensureUnique(long userId, String name) {
        if (storePort.existsByName(userId, name)) {
            throw new IllegalArgumentException("Ya tienes una tienda con ese nombre.");
        }
    }
}
