package com.personalfinancemanagement.presentation.dashboard;

import com.personalfinancemanagement.application.dashboard.DashboardService;
import com.personalfinancemanagement.application.movement.FinancialMovementService;
import com.personalfinancemanagement.application.port.FinancialMovementPort.CategoryTotal;
import com.personalfinancemanagement.domain.movement.MovementType;
import com.personalfinancemanagement.domain.movement.PaymentMethod;
import com.personalfinancemanagement.infrastructure.security.AuthenticatedUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.YearMonth;
import java.time.Clock;
import java.time.LocalDate;
import java.time.Month;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.math.BigDecimal;
import java.util.Locale;
import java.util.List;
import java.util.Comparator;
import java.math.RoundingMode;
import java.util.stream.IntStream;

@Controller
public class DashboardController {
    private final DashboardService dashboardService;
    private final FinancialMovementService movementService;
    private final Clock clock;

    public DashboardController(DashboardService dashboardService, FinancialMovementService movementService, Clock clock) {
        this.dashboardService = dashboardService;
        this.movementService = movementService;
        this.clock = clock;
    }

    @GetMapping({"/", "/dashboard"})
    public String dashboard(@AuthenticationPrincipal AuthenticatedUser user,
                            @RequestParam(required = false) String period,
                            @RequestParam(required = false) Integer year,
                            @RequestParam(name = "month", required = false) Integer selectedMonth,
                            @RequestParam(defaultValue = "month") String mode,
                            Model model) {
        YearMonth selectedPeriod;
        try {
            selectedPeriod = period == null ? YearMonth.now(clock) : YearMonth.parse(period);
        } catch (DateTimeParseException exception) {
            selectedPeriod = YearMonth.now(clock);
            model.addAttribute("periodError", "El periodo seleccionado no es válido.");
        }
        boolean annual = "year".equalsIgnoreCase(mode);
        int selectedYear = year == null ? selectedPeriod.getYear() : year;
        if (selectedYear < 2000 || selectedYear > 2200) {
            selectedYear = selectedPeriod.getYear();
            model.addAttribute("periodError", "El año seleccionado no es válido.");
        }
        if (selectedMonth != null) {
            if (selectedMonth < 1 || selectedMonth > 12) {
                model.addAttribute("periodError", "El mes seleccionado no es válido.");
            } else {
                selectedPeriod = YearMonth.of(selectedYear, selectedMonth);
            }
        }
        if (annual) {
            selectedPeriod = YearMonth.of(selectedYear, selectedPeriod.getMonthValue());
            var summary = dashboardService.summarizeYear(user.id(), selectedYear);
            model.addAttribute("summary", summary);
            model.addAttribute("chartLabels", summary.monthlyTotals().stream()
                    .map(DashboardService.MonthlyTotal::month).toList());
            model.addAttribute("incomeSeries", summary.monthlyTotals().stream()
                    .map(DashboardService.MonthlyTotal::income).toList());
            model.addAttribute("expenseSeries", summary.monthlyTotals().stream()
                    .map(DashboardService.MonthlyTotal::expenses).toList());
            BigDecimal maximum = summary.monthlyTotals().stream()
                    .flatMap(month -> java.util.stream.Stream.of(month.income(), month.expenses()))
                    .max(Comparator.naturalOrder()).orElse(BigDecimal.ZERO);
            model.addAttribute("chartPoints", summary.monthlyTotals().stream()
                    .map(point -> new ChartPoint(point.month(), point.income(), point.expenses(),
                            percentageOf(point.income(), maximum), percentageOf(point.expenses(), maximum)))
                    .toList());
            model.addAttribute("categoryPoints", categoryPoints(summary.expensesByCategory(), summary.expenses()));
            model.addAttribute("periodLabel", "Año " + selectedYear);
        } else {
            var summary = dashboardService.summarize(user.id(), selectedPeriod);
            model.addAttribute("summary", summary);
            model.addAttribute("chartLabels", List.of("Ingresos", "Gastos"));
            model.addAttribute("incomeSeries", List.of(summary.income()));
            model.addAttribute("expenseSeries", List.of(summary.expenses()));
            BigDecimal maximum = summary.income().max(summary.expenses());
            model.addAttribute("comparisonIncomePercent", percentageOf(summary.income(), maximum));
            model.addAttribute("comparisonExpensePercent", percentageOf(summary.expenses(), maximum));
            model.addAttribute("categoryPoints", categoryPoints(summary.expensesByCategory(), summary.expenses()));
            model.addAttribute("periodLabel", selectedPeriod.getMonth().getDisplayName(TextStyle.FULL,
                    Locale.forLanguageTag("es-ES")) + " " + selectedPeriod.getYear());
        }
        model.addAttribute("selectedPeriod", selectedPeriod);
        model.addAttribute("selectedYear", selectedYear);
        model.addAttribute("selectedMode", annual ? "year" : "month");
        model.addAttribute("user", user);
        YearMonth movementPeriod = annual ? YearMonth.of(selectedYear, 1) : selectedPeriod;
        var recentMovements = movementService.search(user.id(), movementPeriod.atDay(1),
                annual ? movementPeriod.plusYears(1).atDay(1) : movementPeriod.plusMonths(1).atDay(1),
                null, 0, 6);
        model.addAttribute("recentMovements", recentMovements.content());
        model.addAttribute("isAnnual", annual);
        model.addAttribute("monthOptions", java.util.Arrays.stream(Month.values())
                .map(value -> new MonthOption(value.getValue(),
                        value.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("es-ES"))))
                .toList());
        model.addAttribute("yearOptions", IntStream.rangeClosed(Math.max(2000, selectedYear - 5),
                Math.min(2200, selectedYear + 1)).boxed().toList());
        var annualChart = annual ? null : dashboardService.summarizeYear(user.id(), selectedYear);
        var chartSummary = annual ? null : annualChart;
        var chartTotals = annual
                ? ((com.personalfinancemanagement.application.dashboard.DashboardService.AnnualDashboardSummary)
                    model.getAttribute("summary")).monthlyTotals()
                : chartSummary.monthlyTotals();
        BigDecimal chartMaximum = chartTotals.stream()
                .flatMap(point -> java.util.stream.Stream.of(point.income(), point.expenses()))
                .max(Comparator.naturalOrder()).orElse(BigDecimal.ZERO);
        model.addAttribute("chartPoints", chartTotals.stream()
                .map(point -> new ChartPoint(point.month(), point.income(), point.expenses(),
                        percentageOf(point.income(), chartMaximum), percentageOf(point.expenses(), chartMaximum)))
                .toList());
        LocalDate until = annual ? LocalDate.of(selectedYear + 1, 1, 1) : selectedPeriod.plusMonths(1).atDay(1);
        BigDecimal cashIncome = movementService.totalByPaymentMethod(user.id(), MovementType.INCOME,
                PaymentMethod.CASH, LocalDate.of(1900, 1, 1), until);
        BigDecimal cashExpenses = movementService.totalByPaymentMethod(user.id(), MovementType.EXPENSE,
                PaymentMethod.CASH, LocalDate.of(1900, 1, 1), until);
        model.addAttribute("cashOnHand", cashIncome.subtract(cashExpenses));
        return "dashboard/overview";
    }

    private List<CategoryPoint> categoryPoints(List<CategoryTotal> categories, BigDecimal total) {
        return categories.stream().map(category -> new CategoryPoint(category.categoryName(), category.amount(),
                percentageOf(category.amount(), total))).toList();
    }

    private int percentageOf(BigDecimal value, BigDecimal maximum) {
        if (maximum.signum() <= 0 || value.signum() <= 0) {
            return 0;
        }
        return value.multiply(new BigDecimal("100")).divide(maximum, 0, RoundingMode.HALF_UP).intValue();
    }

    public record ChartPoint(String month, BigDecimal income, BigDecimal expenses,
                             int incomePercent, int expensePercent) {}

    public record CategoryPoint(String name, BigDecimal amount, int percent) {}
    public record MonthOption(int value, String label) {}
}
