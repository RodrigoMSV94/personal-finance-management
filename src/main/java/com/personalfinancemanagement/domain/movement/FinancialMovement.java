package com.personalfinancemanagement.domain.movement;

import java.math.BigDecimal;
import java.time.LocalDate;

public record FinancialMovement(
        Long id,
        long userId,
        Long categoryId,
        String description,
        BigDecimal amount,
        MovementType movementType,
        LocalDate movementDate,
        PaymentMethod paymentMethod,
        ExpenseType expenseType,
        boolean antExpense,
        String notes) {

    public FinancialMovement {
        if (userId <= 0) {
            throw new IllegalArgumentException("El propietario del movimiento no es válido.");
        }
        if (description == null || description.isBlank() || description.length() > 160) {
            throw new IllegalArgumentException("La descripción debe tener entre 1 y 160 caracteres.");
        }
        if (amount == null || amount.signum() <= 0 || amount.scale() > 2) {
            throw new IllegalArgumentException("El importe debe ser positivo y tener como máximo dos decimales.");
        }
        if (movementType == null || movementDate == null) {
            throw new IllegalArgumentException("El tipo y la fecha del movimiento son obligatorios.");
        }
        if (movementType == MovementType.INCOME && (expenseType != null || antExpense)) {
            throw new IllegalArgumentException("Los ingresos no pueden clasificarse como gastos.");
        }
        if (movementType == MovementType.EXPENSE && expenseType == null) {
            throw new IllegalArgumentException("La clasificación del gasto es obligatoria.");
        }
    }
}
