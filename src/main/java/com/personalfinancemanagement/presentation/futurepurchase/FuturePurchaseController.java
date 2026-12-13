package com.personalfinancemanagement.presentation.futurepurchase;

import com.personalfinancemanagement.application.futurepurchase.FuturePurchasePriority;
import com.personalfinancemanagement.application.futurepurchase.FuturePurchaseService;
import com.personalfinancemanagement.application.futurepurchase.FuturePurchaseTransferService;
import com.personalfinancemanagement.application.port.CategoryPort;
import com.personalfinancemanagement.domain.movement.MovementType;
import com.personalfinancemanagement.infrastructure.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Clock;
import java.time.YearMonth;
import java.util.Arrays;
import java.math.BigDecimal;

@Controller
@RequestMapping("/compras-futuras")
public class FuturePurchaseController {
    private final FuturePurchaseService purchaseService;
    private final FuturePurchaseTransferService transferService;
    private final CategoryPort categoryPort;
    private final Clock clock;

    public FuturePurchaseController(FuturePurchaseService purchaseService, FuturePurchaseTransferService transferService,
                                    CategoryPort categoryPort, Clock clock) {
        this.purchaseService = purchaseService;
        this.transferService = transferService;
        this.categoryPort = categoryPort;
        this.clock = clock;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal AuthenticatedUser user,
                       @RequestParam(required = false) String period, Model model) {
        YearMonth month = parseMonth(period, model);
        model.addAttribute("selectedPeriod", month);
        var purchases = purchaseService.findActiveForUser(user.id());
        model.addAttribute("purchases", purchases);
        model.addAttribute("estimatedTotal", purchases.stream().map(item -> item.estimatedPrice())
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        model.addAttribute("purchaseForm", new FuturePurchaseForm());
        model.addAttribute("expenseCategories", categoryPort.activeFor(user.id(), MovementType.EXPENSE));
        model.addAttribute("priorities", Arrays.asList(FuturePurchasePriority.values()));
        return "future-purchases/planned-purchases";
    }

    @PostMapping
    public String create(@AuthenticationPrincipal AuthenticatedUser user,
                         @Valid @ModelAttribute("purchaseForm") FuturePurchaseForm form,
                         BindingResult result, RedirectAttributes attributes) {
        if (result.hasErrors()) {
            attributes.addFlashAttribute("errorMessage", "Revisa el nombre, precio y prioridad de la compra.");
            return "redirect:/compras-futuras";
        }
        try {
            purchaseService.save(user.id(), form.toPurchase());
            attributes.addFlashAttribute("successMessage", "Compra futura guardada.");
        } catch (IllegalArgumentException exception) {
            attributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/compras-futuras";
    }

    @PostMapping("/{id}/edit")
    public String update(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id,
                         @Valid @ModelAttribute("purchaseForm") FuturePurchaseForm form,
                         BindingResult result, @RequestParam(required = false) String period,
                         RedirectAttributes attributes) {
        if (result.hasErrors()) {
            attributes.addFlashAttribute("errorMessage", "Revisa el nombre, precio y prioridad de la compra.");
            return redirectToPeriod(period);
        }
        try {
            purchaseService.update(user.id(), id, form.toPurchase(id));
            attributes.addFlashAttribute("successMessage", "Compra futura actualizada.");
        } catch (IllegalArgumentException exception) {
            attributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return redirectToPeriod(period);
    }

    @PostMapping("/{id}/add-to-canvas")
    public String addToCanvas(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id,
                              @RequestParam String period, @RequestParam long categoryId,
                              RedirectAttributes attributes) {
        YearMonth month = parseMonth(period, attributes);
        try {
            transferService.addToCanvas(user.id(), id, month, categoryId);
            attributes.addFlashAttribute("successMessage", "La compra se añadió como gasto variable de " + month + ".");
        } catch (IllegalArgumentException exception) {
            attributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/compras-futuras?period=" + month;
    }

    @PostMapping("/{id}/delete")
    public String delete(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id,
                         RedirectAttributes attributes) {
        if (purchaseService.deactivate(user.id(), id)) {
            attributes.addFlashAttribute("successMessage", "Compra futura eliminada.");
        } else {
            attributes.addFlashAttribute("errorMessage", "No se encontró la compra futura.");
        }
        return "redirect:/compras-futuras";
    }

    private YearMonth parseMonth(String value, Model model) {
        try {
            return value == null ? YearMonth.now(clock) : YearMonth.parse(value);
        } catch (RuntimeException exception) {
            model.addAttribute("periodError", "El mes seleccionado no es válido.");
            return YearMonth.now(clock);
        }
    }

    private YearMonth parseMonth(String value, RedirectAttributes attributes) {
        try {
            return YearMonth.parse(value);
        } catch (RuntimeException exception) {
            attributes.addFlashAttribute("errorMessage", "El mes seleccionado no es válido.");
            return YearMonth.now(clock);
        }
    }

    private String redirectToPeriod(String period) {
        return period == null || period.isBlank() ? "redirect:/compras-futuras"
                : "redirect:/compras-futuras?period=" + period;
    }
}
