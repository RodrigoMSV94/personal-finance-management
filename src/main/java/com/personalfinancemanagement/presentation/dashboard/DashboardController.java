package com.personalfinancemanagement.presentation.dashboard;

import com.personalfinancemanagement.application.dashboard.DashboardService;
import com.personalfinancemanagement.infrastructure.security.AuthenticatedUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.YearMonth;
import java.time.Clock;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.List;

@Controller
public class DashboardController {
    private final DashboardService dashboardService;
    private final Clock clock;

    public DashboardController(DashboardService dashboardService, Clock clock) {
        this.dashboardService = dashboardService;
        this.clock = clock;
    }

    @GetMapping("/")
    public String dashboard(@AuthenticationPrincipal AuthenticatedUser user,
                            @RequestParam(required = false) String period,
                            @RequestParam(required = false) Integer year,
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
            model.addAttribute("periodLabel", "Año " + selectedYear);
        } else {
            var summary = dashboardService.summarize(user.id(), selectedPeriod);
            model.addAttribute("summary", summary);
            model.addAttribute("chartLabels", List.of("Ingresos", "Gastos"));
            model.addAttribute("incomeSeries", List.of(summary.income()));
            model.addAttribute("expenseSeries", List.of(summary.expenses()));
            model.addAttribute("periodLabel", selectedPeriod.getMonth().getDisplayName(TextStyle.FULL,
                    Locale.forLanguageTag("es-ES")) + " " + selectedPeriod.getYear());
        }
        model.addAttribute("selectedPeriod", selectedPeriod);
        model.addAttribute("selectedYear", selectedYear);
        model.addAttribute("selectedMode", annual ? "year" : "month");
        model.addAttribute("user", user);
        return "dashboard/index";
    }
}
