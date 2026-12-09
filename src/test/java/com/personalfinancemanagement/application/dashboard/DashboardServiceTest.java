package com.personalfinancemanagement.application.dashboard;

import com.personalfinancemanagement.application.port.FinancialMovementPort;
import com.personalfinancemanagement.domain.movement.ExpenseType;
import com.personalfinancemanagement.domain.movement.MovementType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {
    @Mock
    private FinancialMovementPort movementPort;
    private DashboardService dashboardService;

    @BeforeEach
    void setUp() {
        dashboardService = new DashboardService(movementPort);
    }

    @Test
    void calculatesMonthlyBalanceAndSavingsRateFromAggregates() {
        LocalDate from = LocalDate.of(2026, 12, 1);
        LocalDate until = LocalDate.of(2027, 1, 1);
        when(movementPort.totalForUser(7, MovementType.INCOME, from, until)).thenReturn(new BigDecimal("2000.00"));
        when(movementPort.totalForUser(7, MovementType.EXPENSE, from, until)).thenReturn(new BigDecimal("1250.00"));
        when(movementPort.totalExpensesByClassification(7, ExpenseType.FIXED, from, until)).thenReturn(new BigDecimal("600.00"));
        when(movementPort.totalExpensesByClassification(7, ExpenseType.VARIABLE, from, until)).thenReturn(new BigDecimal("500.00"));
        when(movementPort.totalExpensesByClassification(7, ExpenseType.OCCASIONAL, from, until)).thenReturn(new BigDecimal("150.00"));
        when(movementPort.totalAntExpenses(7, from, until)).thenReturn(new BigDecimal("40.00"));
        when(movementPort.countForUser(7, from, until)).thenReturn(12L);
        when(movementPort.categoryTotals(7, MovementType.EXPENSE, from, until)).thenReturn(List.of());

        var result = dashboardService.summarize(7, YearMonth.of(2026, 12));

        assertEquals(new BigDecimal("750.00"), result.balance());
        assertEquals(new BigDecimal("37.50"), result.savingsRate());
        assertEquals(new BigDecimal("600.00"), result.fixedExpenses());
        assertEquals(12L, result.movementCount());
    }

    @Test
    void returnsZeroSavingsRateWhenThereIsNoIncome() {
        LocalDate from = LocalDate.of(2026, 12, 1);
        LocalDate until = LocalDate.of(2027, 1, 1);
        when(movementPort.totalForUser(7, MovementType.INCOME, from, until)).thenReturn(BigDecimal.ZERO);
        when(movementPort.totalForUser(7, MovementType.EXPENSE, from, until)).thenReturn(new BigDecimal("10.00"));
        when(movementPort.totalExpensesByClassification(7, ExpenseType.FIXED, from, until)).thenReturn(BigDecimal.ZERO);
        when(movementPort.totalExpensesByClassification(7, ExpenseType.VARIABLE, from, until)).thenReturn(BigDecimal.ZERO);
        when(movementPort.totalExpensesByClassification(7, ExpenseType.OCCASIONAL, from, until)).thenReturn(BigDecimal.ZERO);
        when(movementPort.totalAntExpenses(7, from, until)).thenReturn(BigDecimal.ZERO);
        when(movementPort.countForUser(7, from, until)).thenReturn(1L);
        when(movementPort.categoryTotals(7, MovementType.EXPENSE, from, until)).thenReturn(List.of());

        var result = dashboardService.summarize(7, YearMonth.of(2026, 12));

        assertEquals(new BigDecimal("-10.00"), result.balance());
        assertEquals(BigDecimal.ZERO.setScale(0), result.savingsRate());
    }
}
