package com.personalfinancemanagement.application.dashboard;

import com.personalfinancemanagement.application.port.FinancialMovementPort;
import com.personalfinancemanagement.application.port.FinancialMovementPort.CategoryTotal;
import com.personalfinancemanagement.domain.movement.MovementType;
import com.personalfinancemanagement.domain.movement.ExpenseType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Service
public class DashboardService {
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private final FinancialMovementPort movementPort;

    public DashboardService(FinancialMovementPort movementPort) {
        this.movementPort = movementPort;
    }

    @Transactional(readOnly = true)
    public DashboardSummary summarize(long userId, YearMonth period) {
        LocalDate from = period.atDay(1);
        LocalDate until = period.plusMonths(1).atDay(1);
        BigDecimal income = movementPort.totalForUser(userId, MovementType.INCOME, from, until);
        BigDecimal expense = movementPort.totalForUser(userId, MovementType.EXPENSE, from, until);
        BigDecimal fixed = movementPort.totalExpensesByClassification(userId, ExpenseType.FIXED, from, until);
        BigDecimal variable = movementPort.totalExpensesByClassification(userId, ExpenseType.VARIABLE, from, until);
        BigDecimal occasional = movementPort.totalExpensesByClassification(userId, ExpenseType.OCCASIONAL, from, until);
        BigDecimal ant = movementPort.totalAntExpenses(userId, from, until);
        BigDecimal savings = income.subtract(expense);
        BigDecimal savingsRate = income.signum() == 0 ? BigDecimal.ZERO
                : savings.multiply(HUNDRED).divide(income, 2, RoundingMode.HALF_UP);
        return new DashboardSummary(period, income, expense, savings, savingsRate, fixed, variable, occasional,
                ant, movementPort.countForUser(userId, from, until),
                movementPort.categoryTotals(userId, MovementType.EXPENSE, from, until));
    }

    public record DashboardSummary(YearMonth period, BigDecimal income, BigDecimal expenses, BigDecimal balance,
                                   BigDecimal savingsRate, BigDecimal fixedExpenses, BigDecimal variableExpenses,
                                   BigDecimal occasionalExpenses, BigDecimal antExpenses, long movementCount,
                                   List<CategoryTotal> expensesByCategory) {}
}
