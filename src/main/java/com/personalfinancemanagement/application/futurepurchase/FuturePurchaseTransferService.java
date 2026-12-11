package com.personalfinancemanagement.application.futurepurchase;

import com.personalfinancemanagement.application.fixedexpense.FixedExpenseDraft;
import com.personalfinancemanagement.application.fixedexpense.FixedExpenseService;
import com.personalfinancemanagement.domain.movement.ExpenseType;
import com.personalfinancemanagement.domain.movement.MovementType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;

@Service
public class FuturePurchaseTransferService {
    private final FuturePurchaseService purchaseService;
    private final FixedExpenseService fixedExpenseService;

    public FuturePurchaseTransferService(FuturePurchaseService purchaseService, FixedExpenseService fixedExpenseService) {
        this.purchaseService = purchaseService;
        this.fixedExpenseService = fixedExpenseService;
    }

    @Transactional
    public void addToCanvas(long userId, long purchaseId, YearMonth month, long categoryId) {
        FuturePurchase purchase = purchaseService.findForUser(userId, purchaseId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la compra futura."));
        if (purchase.addedToCanvas()) {
            throw new IllegalArgumentException("Esta compra ya se añadió a un lienzo.");
        }
        fixedExpenseService.createDraft(userId, month, new FixedExpenseDraft(null, null, purchase.name(),
                purchase.estimatedPrice(), categoryId, MovementType.EXPENSE, ExpenseType.VARIABLE,
                null, purchase.notes(), null));
        if (!purchaseService.markAddedToCanvas(userId, purchaseId)) {
            throw new IllegalArgumentException("No se pudo añadir la compra al lienzo.");
        }
    }
}
