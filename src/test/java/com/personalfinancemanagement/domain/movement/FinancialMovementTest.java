package com.personalfinancemanagement.domain.movement;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertThrows;

class FinancialMovementTest {
    @Test
    void rejectsNonPositiveAmounts() {
        assertThrows(IllegalArgumentException.class, () -> new FinancialMovement(null, 1, null, "Compra",
                BigDecimal.ZERO, MovementType.EXPENSE, LocalDate.now(), null, ExpenseType.VARIABLE, false, null));
    }

    @Test
    void rejectsExpenseWithoutClassification() {
        assertThrows(IllegalArgumentException.class, () -> new FinancialMovement(null, 1, null, "Compra",
                new BigDecimal("3.50"), MovementType.EXPENSE, LocalDate.now(), null, null, false, null));
    }

    @Test
    void rejectsAntExpenseFlagOnIncome() {
        assertThrows(IllegalArgumentException.class, () -> new FinancialMovement(null, 1, null, "Salario",
                new BigDecimal("1500.00"), MovementType.INCOME, LocalDate.now(), null, null, true, null));
    }
}
