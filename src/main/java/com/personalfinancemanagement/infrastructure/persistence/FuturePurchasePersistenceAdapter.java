package com.personalfinancemanagement.infrastructure.persistence;

import com.personalfinancemanagement.application.futurepurchase.FuturePurchase;
import com.personalfinancemanagement.application.port.FuturePurchasePort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Component
class FuturePurchasePersistenceAdapter implements FuturePurchasePort {
    private final FuturePurchaseJpaRepository purchases;
    private final UserJpaRepository users;

    FuturePurchasePersistenceAdapter(FuturePurchaseJpaRepository purchases, UserJpaRepository users) {
        this.purchases = purchases;
        this.users = users;
    }

    @Override
    @Transactional(readOnly = true)
    public List<FuturePurchase> findActiveForUser(long userId) {
        return purchases.findByUserIdAndActiveTrueOrderByPriorityDescCreatedAtDesc(userId)
                .stream().map(this::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FuturePurchase> findForUser(long userId, long id) {
        return purchases.findByIdAndUserIdAndActiveTrue(id, userId).map(this::toDomain);
    }

    @Override
    @Transactional
    public FuturePurchase save(long userId, FuturePurchase value) {
        FuturePurchaseJpaEntity entity;
        if (value.id() == null) {
            entity = new FuturePurchaseJpaEntity();
            entity.setUser(users.getReferenceById(userId));
        } else {
            entity = purchases.findByIdAndUserIdAndActiveTrue(value.id(), userId)
                    .orElseThrow(() -> new IllegalArgumentException("No se encontró la compra futura."));
            if (entity.isAddedToCanvas()) {
                throw new IllegalArgumentException("Esta compra ya se añadió a un lienzo.");
            }
        }
        entity.setName(value.name());
        entity.setEstimatedPrice(value.estimatedPrice());
        entity.setPriority(value.priority());
        entity.setNotes(value.notes());
        return toDomain(purchases.save(entity));
    }

    @Override
    @Transactional
    public boolean markAddedToCanvas(long userId, long id) {
        return purchases.findByIdAndUserIdAndActiveTrue(id, userId).map(purchase -> {
            if (purchase.isAddedToCanvas()) {
                return false;
            }
            purchase.setAddedToCanvas(true);
            return true;
        }).orElse(false);
    }

    @Override
    @Transactional
    public boolean deactivate(long userId, long id) {
        return purchases.findByIdAndUserIdAndActiveTrue(id, userId).map(purchase -> {
            purchase.setActive(false);
            return true;
        }).orElse(false);
    }

    private FuturePurchase toDomain(FuturePurchaseJpaEntity entity) {
        return new FuturePurchase(entity.getId(), entity.getName(), entity.getEstimatedPrice(), entity.getPriority(),
                entity.getNotes(), entity.isAddedToCanvas(), entity.getCreatedAt());
    }
}
