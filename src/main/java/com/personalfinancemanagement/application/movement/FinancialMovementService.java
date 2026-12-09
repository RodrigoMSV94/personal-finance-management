package com.personalfinancemanagement.application.movement;

import com.personalfinancemanagement.application.port.FinancialMovementPort;
import com.personalfinancemanagement.application.port.FinancialMovementPort.MovementPage;
import com.personalfinancemanagement.domain.movement.FinancialMovement;
import com.personalfinancemanagement.domain.movement.MovementType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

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
    public MovementPage search(long userId, LocalDate from, LocalDate until, MovementType type, int page, int pageSize) {
        return movementPort.findForUser(userId, from, until, type, page, pageSize);
    }
}
