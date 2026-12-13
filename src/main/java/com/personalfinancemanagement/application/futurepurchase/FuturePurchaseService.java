package com.personalfinancemanagement.application.futurepurchase;

import com.personalfinancemanagement.application.port.FuturePurchasePort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
public class FuturePurchaseService {
    private final FuturePurchasePort purchasePort;

    public FuturePurchaseService(FuturePurchasePort purchasePort) {
        this.purchasePort = purchasePort;
    }

    @Transactional(readOnly = true)
    public List<FuturePurchase> findActiveForUser(long userId) {
        return purchasePort.findActiveForUser(userId);
    }

    @Transactional(readOnly = true)
    public Optional<FuturePurchase> findForUser(long userId, long id) {
        return purchasePort.findForUser(userId, id);
    }

    @Transactional
    public FuturePurchase save(long userId, FuturePurchase purchase) {
        if (purchase.name() == null || purchase.name().isBlank() || purchase.name().trim().length() > 120) {
            throw new IllegalArgumentException("El nombre debe tener entre 1 y 120 caracteres.");
        }
        if (purchase.estimatedPrice() == null || purchase.estimatedPrice().signum() < 0
                || purchase.estimatedPrice().scale() > 2) {
            throw new IllegalArgumentException("El precio estimado debe ser válido y no negativo.");
        }
        if (purchase.priority() == null) {
            throw new IllegalArgumentException("Selecciona la prioridad.");
        }
        if (purchase.notes() != null && purchase.notes().length() > 1000) {
            throw new IllegalArgumentException("Las notas no pueden superar 1000 caracteres.");
        }
        return purchasePort.save(userId, new FuturePurchase(purchase.id(), purchase.name().trim(),
                purchase.estimatedPrice().setScale(2, java.math.RoundingMode.HALF_UP),
                purchase.priority(), blankToNull(purchase.notes()), false, purchase.createdAt()));
    }

    @Transactional
    public FuturePurchase update(long userId, long id, FuturePurchase purchase) {
        FuturePurchase existing = purchasePort.findForUser(userId, id)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la compra futura."));
        return save(userId, new FuturePurchase(id, purchase.name(), purchase.estimatedPrice(), purchase.priority(),
                purchase.notes(), existing.addedToCanvas(), existing.createdAt()));
    }

    @Transactional
    public boolean markAddedToCanvas(long userId, long id) {
        return purchasePort.markAddedToCanvas(userId, id);
    }

    @Transactional
    public boolean deactivate(long userId, long id) {
        return purchasePort.deactivate(userId, id);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
