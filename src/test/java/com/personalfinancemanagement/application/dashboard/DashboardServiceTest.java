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
import java.time.Month;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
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

    @Test
    void summarizesTheYearAndProvidesMonthlyIncomeAndExpenseSeries() {
        LocalDate yearStart = LocalDate.of(2026, 1, 1);
        LocalDate nextYear = LocalDate.of(2027, 1, 1);
        lenient().when(movementPort.totalForUser(eq(7L), eq(MovementType.INCOME), any(), any()))
                .thenReturn(BigDecimal.ZERO);
        lenient().when(movementPort.totalForUser(eq(7L), eq(MovementType.EXPENSE), any(), any()))
                .thenReturn(BigDecimal.ZERO);
        when(movementPort.totalForUser(7, MovementType.INCOME, yearStart, nextYear))
                .thenReturn(new BigDecimal("24000.00"));
        when(movementPort.totalForUser(7, MovementType.EXPENSE, yearStart, nextYear))
                .thenReturn(new BigDecimal("15000.00"));
        when(movementPort.totalForUser(7, MovementType.INCOME,
                LocalDate.of(2026, Month.JANUARY, 1), LocalDate.of(2026, Month.FEBRUARY, 1)))
                .thenReturn(new BigDecimal("2000.00"));
        when(movementPort.totalForUser(7, MovementType.EXPENSE,
                LocalDate.of(2026, Month.JANUARY, 1), LocalDate.of(2026, Month.FEBRUARY, 1)))
                .thenReturn(new BigDecimal("1200.00"));
        when(movementPort.totalExpensesByClassification(7, ExpenseType.FIXED, yearStart, nextYear))
                .thenReturn(new BigDecimal("8000.00"));
        when(movementPort.totalExpensesByClassification(7, ExpenseType.VARIABLE, yearStart, nextYear))
                .thenReturn(new BigDecimal("5000.00"));
        when(movementPort.totalExpensesByClassification(7, ExpenseType.OCCASIONAL, yearStart, nextYear))
                .thenReturn(new BigDecimal("2000.00"));
        when(movementPort.totalAntExpenses(7, yearStart, nextYear)).thenReturn(new BigDecimal("250.00"));
        when(movementPort.countForUser(7, yearStart, nextYear)).thenReturn(120L);
        when(movementPort.categoryTotals(7, MovementType.EXPENSE, yearStart, nextYear)).thenReturn(List.of());

        var result = dashboardService.summarizeYear(7, 2026);

        assertEquals(new BigDecimal("9000.00"), result.balance());
        assertEquals(new BigDecimal("37.50"), result.savingsRate());
        assertEquals(new BigDecimal("8000.00"), result.fixedExpenses());
        assertEquals(120L, result.movementCount());
        assertEquals("ene", result.monthlyTotals().get(0).month());
        assertEquals(new BigDecimal("2000.00"), result.monthlyTotals().get(0).income());
        assertEquals(new BigDecimal("1200.00"), result.monthlyTotals().get(0).expenses());
        assertEquals(12, result.monthlyTotals().size());
    }
}
