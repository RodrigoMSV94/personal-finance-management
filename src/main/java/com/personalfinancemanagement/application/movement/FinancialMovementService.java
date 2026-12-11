package com.personalfinancemanagement.application.movement;

import com.personalfinancemanagement.application.port.FinancialMovementPort;
import com.personalfinancemanagement.application.port.FinancialMovementPort.MovementPage;
import com.personalfinancemanagement.domain.movement.FinancialMovement;
import com.personalfinancemanagement.domain.movement.MovementType;
import com.personalfinancemanagement.domain.movement.PaymentMethod;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Optional;

@Service
public class FinancialMovementService {
    private final FinancialMovementPort movementPort;

    public FinancialMovementService(FinancialMovementPort movementPort) {
        this.movementPort = movementPort;
    }

    @Transactional
    public FinancialMovement record(FinancialMovement movement) {
        return movementPort.save(movement);
    }

    @Transactional(readOnly = true)
    public Optional<FinancialMovement> findByIdForUser(long id, long userId) {
        return movementPort.findByIdForUser(id, userId);
    }

    @Transactional
    public FinancialMovement update(long id, long userId, FinancialMovement movement) {
        FinancialMovement existing = movementPort.findByIdForUser(id, userId)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el movimiento."));
        if (existing.movementType() != movement.movementType()) {
            throw new IllegalArgumentException("No se puede cambiar el tipo de un movimiento existente.");
        }
        return movementPort.updateForUser(id, userId, movement);
    }

    @Transactional(readOnly = true)
    public MovementPage search(long userId, LocalDate from, LocalDate until, MovementType type, int page, int pageSize) {
        return movementPort.findForUser(userId, from, until, type, page, pageSize);
    }

    @Transactional(readOnly = true)
    public BigDecimal totalByPaymentMethod(long userId, MovementType type, PaymentMethod paymentMethod,
                                           LocalDate from, LocalDate until) {
        return movementPort.totalForUserByPaymentMethod(userId, type, paymentMethod, from, until);
    }
}
