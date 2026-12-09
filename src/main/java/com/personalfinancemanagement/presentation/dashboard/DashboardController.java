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
                            @RequestParam(required = false) String period, Model model) {
        YearMonth selectedPeriod;
        try {
            selectedPeriod = period == null ? YearMonth.now(clock) : YearMonth.parse(period);
        } catch (DateTimeParseException exception) {
            selectedPeriod = YearMonth.now(clock);
            model.addAttribute("periodError", "El periodo seleccionado no es válido.");
        }
        model.addAttribute("summary", dashboardService.summarize(user.id(), selectedPeriod));
        model.addAttribute("selectedPeriod", selectedPeriod);
        model.addAttribute("user", user);
        return "dashboard/index";
    }
}
