package com.personalfinancemanagement.presentation.movement;

import com.personalfinancemanagement.application.movement.FinancialMovementService;
import com.personalfinancemanagement.application.port.CategoryPort;
import com.personalfinancemanagement.application.port.FinancialMovementPort.MovementPage;
import com.personalfinancemanagement.domain.movement.FinancialMovement;
import com.personalfinancemanagement.domain.movement.ExpenseType;
import com.personalfinancemanagement.domain.movement.MovementType;
import com.personalfinancemanagement.infrastructure.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;

@Controller
@RequestMapping("/movements")
public class MovementController {
    private final FinancialMovementService movementService;
    private final CategoryPort categoryPort;
    private final Clock clock;

    public MovementController(FinancialMovementService movementService, CategoryPort categoryPort, Clock clock) {
        this.movementService = movementService;
        this.categoryPort = categoryPort;
        this.clock = clock;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal AuthenticatedUser user,
                       @RequestParam(required = false) String period,
                       @RequestParam(required = false) MovementType type,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        YearMonth month;
        try {
            month = period == null ? YearMonth.now(clock) : YearMonth.parse(period);
        } catch (RuntimeException exception) {
            month = YearMonth.now(clock);
            model.addAttribute("periodError", "El periodo seleccionado no es válido.");
        }
        model.addAttribute("movements", movementService.search(user.id(), month.atDay(1), month.plusMonths(1).atDay(1),
                type, Math.max(0, page), 20));
        model.addAttribute("selectedPeriod", month);
        model.addAttribute("selectedType", type);
        return "movements/list";
    }

    @GetMapping("/new")
    public String createForm(@AuthenticationPrincipal AuthenticatedUser user,
                             @RequestParam MovementType type, Model model) {
        CreateMovementForm form = new CreateMovementForm();
        form.setMovementDate(LocalDate.now(clock));
        model.addAttribute("form", form);
        model.addAttribute("movementType", type);
        model.addAttribute("editing", false);
        model.addAttribute("categories", categoryPort.activeFor(user.id(), type));
        return "movements/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id, Model model) {
        FinancialMovement movement = movementService.findByIdForUser(id, user.id())
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND));
        CreateMovementForm form = new CreateMovementForm();
        form.setDescription(movement.description());
        form.setAmount(movement.amount());
        form.setMovementDate(movement.movementDate());
        form.setCategoryId(movement.categoryId());
        form.setPaymentMethod(movement.paymentMethod());
        form.setExpenseType(movement.expenseType());
        form.setAntExpense(movement.antExpense());
        form.setNotes(movement.notes());
        model.addAttribute("form", form);
        model.addAttribute("movementType", movement.movementType());
        model.addAttribute("movementId", id);
        model.addAttribute("editing", true);
        model.addAttribute("categories", categoryPort.activeFor(user.id(), movement.movementType()));
        return "movements/form";
    }

    @PostMapping
    public String create(@AuthenticationPrincipal AuthenticatedUser user,
                         @RequestParam MovementType type,
                         @Valid @ModelAttribute("form") CreateMovementForm form,
                         BindingResult bindingResult, Model model) {
        if (type == MovementType.INCOME && (form.getExpenseType() != null || form.isAntExpense())) {
            bindingResult.reject("invalidIncomeFields", "Los ingresos no admiten clasificación de gasto.");
        }
        if (type == MovementType.EXPENSE && form.getExpenseType() == null) {
            bindingResult.rejectValue("expenseType", "required", "Selecciona la clasificación del gasto.");
        }
        if (bindingResult.hasErrors()) {
            model.addAttribute("movementType", type);
            model.addAttribute("editing", false);
            model.addAttribute("categories", categoryPort.activeFor(user.id(), type));
            return "movements/form";
        }
        try {
            movementService.record(new FinancialMovement(null, user.id(), form.getCategoryId(), form.getDescription(),
                    form.getAmount(), type, form.getMovementDate(), form.getPaymentMethod(),
                    type == MovementType.EXPENSE ? form.getExpenseType() : null,
                    type == MovementType.EXPENSE && form.isAntExpense(), form.getNotes()));
        } catch (IllegalArgumentException exception) {
            bindingResult.reject("invalidMovement", exception.getMessage());
            model.addAttribute("movementType", type);
            model.addAttribute("editing", false);
            model.addAttribute("categories", categoryPort.activeFor(user.id(), type));
            return "movements/form";
        }
        return "redirect:/movements?period=" + YearMonth.from(form.getMovementDate());
    }

    @PostMapping("/{id}")
    public String update(@AuthenticationPrincipal AuthenticatedUser user,
                         @PathVariable long id,
                         @RequestParam MovementType type,
                         @Valid @ModelAttribute("form") CreateMovementForm form,
                         BindingResult bindingResult, Model model) {
        if (type == MovementType.INCOME && (form.getExpenseType() != null || form.isAntExpense())) {
            bindingResult.reject("invalidIncomeFields", "Los ingresos no admiten clasificación de gasto.");
        }
        if (type == MovementType.EXPENSE && form.getExpenseType() == null) {
            bindingResult.rejectValue("expenseType", "required", "Selecciona la clasificación del gasto.");
        }
        if (bindingResult.hasErrors()) {
            model.addAttribute("movementType", type);
            model.addAttribute("movementId", id);
            model.addAttribute("editing", true);
            model.addAttribute("categories", categoryPort.activeFor(user.id(), type));
            return "movements/form";
        }
        try {
            movementService.update(id, user.id(), new FinancialMovement(id, user.id(), form.getCategoryId(),
                    form.getDescription(), form.getAmount(), type, form.getMovementDate(), form.getPaymentMethod(),
                    type == MovementType.EXPENSE ? form.getExpenseType() : null,
                    type == MovementType.EXPENSE && form.isAntExpense(), form.getNotes()));
        } catch (IllegalArgumentException exception) {
            bindingResult.reject("invalidMovement", exception.getMessage());
            model.addAttribute("movementType", type);
            model.addAttribute("movementId", id);
            model.addAttribute("editing", true);
            model.addAttribute("categories", categoryPort.activeFor(user.id(), type));
            return "movements/form";
        }
        return "redirect:/movements?period=" + YearMonth.from(form.getMovementDate());
    }
}
