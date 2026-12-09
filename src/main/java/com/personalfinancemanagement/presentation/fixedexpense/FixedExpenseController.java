package com.personalfinancemanagement.presentation.fixedexpense;

import com.personalfinancemanagement.application.fixedexpense.FixedExpenseDraft;
import com.personalfinancemanagement.application.fixedexpense.FixedExpenseService;
import com.personalfinancemanagement.application.fixedexpense.FixedExpenseTemplate;
import com.personalfinancemanagement.application.port.CategoryPort;
import com.personalfinancemanagement.domain.movement.ExpenseType;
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

@Controller
@RequestMapping("/fixed-expenses")
public class FixedExpenseController {
    private final FixedExpenseService fixedExpenseService;
    private final CategoryPort categoryPort;
    private final Clock clock;

    public FixedExpenseController(FixedExpenseService fixedExpenseService, CategoryPort categoryPort, Clock clock) {
        this.fixedExpenseService = fixedExpenseService;
        this.categoryPort = categoryPort;
        this.clock = clock;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal AuthenticatedUser user,
                       @RequestParam(required = false) String period, Model model) {
        YearMonth month = parseMonth(period, model);
        model.addAttribute("selectedPeriod", month);
        model.addAttribute("templates", fixedExpenseService.templates(user.id()));
        model.addAttribute("drafts", fixedExpenseService.drafts(user.id(), month));
        model.addAttribute("templateForm", new FixedExpenseForm());
        model.addAttribute("categories", categoryPort.activeFor(user.id(), MovementType.EXPENSE));
        return "fixed-expenses/list";
    }

    @PostMapping("/templates")
    public String addTemplate(@AuthenticationPrincipal AuthenticatedUser user,
                              @Valid @ModelAttribute("templateForm") FixedExpenseForm form,
                              BindingResult result,
                              @RequestParam String period,
                              RedirectAttributes attributes) {
        YearMonth month = parseMonth(period, attributes);
        if (result.hasErrors()) {
            attributes.addFlashAttribute("errorMessage", "Revisa los datos del gasto fijo.");
            return redirect(month);
        }
        try {
            FixedExpenseTemplate template = fixedExpenseService.saveTemplate(user.id(), toTemplate(null, form));
            fixedExpenseService.createDraftFromTemplate(user.id(), template.id(), month);
            attributes.addFlashAttribute("successMessage",
                    "Plantilla guardada y añadida a los gastos de este mes; ya puedes confirmarla.");
        } catch (IllegalArgumentException exception) {
            attributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return redirect(month);
    }

    @PostMapping("/templates/{id}")
    public String updateTemplate(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id,
                                 @Valid @ModelAttribute FixedExpenseForm form, BindingResult result,
                                 @RequestParam String period, RedirectAttributes attributes) {
        YearMonth month = parseMonth(period, attributes);
        if (result.hasErrors()) {
            attributes.addFlashAttribute("errorMessage", "Revisa los datos del gasto fijo.");
            return redirect(month);
        }
        try {
            fixedExpenseService.saveTemplate(user.id(), toTemplate(id, form));
            attributes.addFlashAttribute("successMessage", "Plantilla actualizada.");
        } catch (IllegalArgumentException exception) {
            attributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return redirect(month);
    }

    @PostMapping("/templates/{id}/deactivate")
    public String deactivateTemplate(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id,
                                     @RequestParam String period, RedirectAttributes attributes) {
        YearMonth month = parseMonth(period, attributes);
        if (!fixedExpenseService.deactivateTemplate(user.id(), id)) {
            attributes.addFlashAttribute("errorMessage", "No se encontró la plantilla.");
        } else {
            attributes.addFlashAttribute("successMessage", "Plantilla desactivada; los borradores anteriores se conservan.");
        }
        return redirect(month);
    }

    @PostMapping("/templates/{id}/delete")
    public String deleteTemplate(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id,
                                 @RequestParam String period, RedirectAttributes attributes) {
        YearMonth month = parseMonth(period, attributes);
        if (fixedExpenseService.deleteTemplate(user.id(), id)) {
            attributes.addFlashAttribute("successMessage",
                    "Plantilla eliminada; los gastos y movimientos de meses anteriores se conservan.");
        } else {
            attributes.addFlashAttribute("errorMessage", "No se encontró la plantilla.");
        }
        return redirect(month);
    }

    @PostMapping("/templates/{id}/add-to-month")
    public String addTemplateToMonth(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id,
                                     @RequestParam String period, RedirectAttributes attributes) {
        YearMonth month = parseMonth(period, attributes);
        if (fixedExpenseService.createDraftFromTemplate(user.id(), id, month)) {
            attributes.addFlashAttribute("successMessage",
                    "Gasto añadido al mes seleccionado desde la plantilla.");
        } else {
            attributes.addFlashAttribute("errorMessage",
                    "Ese gasto ya está en el mes o la plantilla no está disponible.");
        }
        return redirectToMonthlyExpenses(month);
    }

    @PostMapping("/drafts/generate/{expenseType}")
    public String generateDrafts(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable ExpenseType expenseType,
                                 @RequestParam String period,
                                 RedirectAttributes attributes) {
        YearMonth month = parseMonth(period, attributes);
        int created = fixedExpenseService.prepareDrafts(user.id(), month, expenseType);
        String label = expenseType == ExpenseType.FIXED ? "fijos" : "variables";
        attributes.addFlashAttribute(created == 0 ? "errorMessage" : "successMessage",
                created == 0 ? "No hay nuevos gastos " + label + " para copiar en este mes." :
                        "Se crearon " + created + " borradores de gastos " + label + "; revísalos antes de registrarlos.");
        return redirect(month);
    }

    @PostMapping("/drafts/{id}")
    public String updateDraft(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id,
                              @Valid @ModelAttribute FixedExpenseForm form, BindingResult result,
                              @RequestParam String period, RedirectAttributes attributes) {
        YearMonth month = parseMonth(period, attributes);
        if (result.hasErrors()) {
            attributes.addFlashAttribute("errorMessage", "Revisa los datos del borrador.");
            return redirect(month);
        }
        try {
            fixedExpenseService.updateDraft(user.id(), id, new FixedExpenseDraft(id, null,
                    form.getDescription(), form.getAmount(), form.getCategoryId(),
                    form.getExpenseType(), form.getPaymentMethod(), form.getNotes(), null));
            attributes.addFlashAttribute("successMessage", "Borrador actualizado.");
        } catch (IllegalArgumentException exception) {
            attributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return redirect(month);
    }

    @PostMapping("/drafts/{id}/remove")
    public String removeDraft(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id,
                              @RequestParam String period, RedirectAttributes attributes) {
        YearMonth month = parseMonth(period, attributes);
        if (fixedExpenseService.removeDraft(user.id(), id)) {
            attributes.addFlashAttribute("successMessage", "Gasto quitado del mes; el movimiento registrado se conserva.");
        } else {
            attributes.addFlashAttribute("errorMessage", "No se encontró el gasto de este mes.");
        }
        return redirect(month);
    }

    @PostMapping("/drafts/register-all")
    public String registerAllDrafts(@AuthenticationPrincipal AuthenticatedUser user, @RequestParam String period,
                                    RedirectAttributes attributes) {
        YearMonth month = parseMonth(period, attributes);
        int registered = fixedExpenseService.registerAllDrafts(user.id(), month);
        attributes.addFlashAttribute(registered == 0 ? "errorMessage" : "successMessage",
                registered == 0 ? "No hay gastos pendientes con un importe mayor que 0 €." :
                        "Se confirmaron " + registered + (registered == 1 ? " gasto." : " gastos."));
        return redirectToMonthlyExpenses(month);
    }

    @PostMapping("/drafts/{id}/register")
    public String registerDraft(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id,
                                @Valid @ModelAttribute FixedExpenseForm form, BindingResult result,
                                @RequestParam String period, RedirectAttributes attributes) {
        YearMonth month = parseMonth(period, attributes);
        if (result.hasErrors()) {
            attributes.addFlashAttribute("errorMessage", "Revisa los datos del gasto antes de confirmarlo.");
            return redirectToMonthlyExpenses(month);
        }
        try {
            return fixedExpenseService.confirmDraft(user.id(), id, new FixedExpenseDraft(id, null,
                    form.getDescription(), form.getAmount(), form.getCategoryId(),
                    form.getExpenseType(), form.getPaymentMethod(), form.getNotes(), null))
                    .map(draft -> {
                        attributes.addFlashAttribute(draft.movementId() == null ? "errorMessage" : "successMessage",
                                draft.movementId() == null ? "No se pudo registrar el gasto." : "Gasto registrado.");
                        return redirectToMonthlyExpenses(month);
                    })
                    .orElseGet(() -> {
                        attributes.addFlashAttribute("errorMessage", "No se encontró el borrador.");
                        return redirectToMonthlyExpenses(month);
                    });
        } catch (IllegalArgumentException exception) {
            attributes.addFlashAttribute("errorMessage", exception.getMessage());
            return redirectToMonthlyExpenses(month);
        }
    }

    private FixedExpenseTemplate toTemplate(Long id, FixedExpenseForm form) {
        return new FixedExpenseTemplate(id, form.getDescription(), form.getAmount(),
                form.getCategoryId(), form.getExpenseType(), form.getPaymentMethod(), form.getNotes());
    }

    private String redirect(YearMonth month) {
        return "redirect:/fixed-expenses?period=" + month;
    }

    private String redirectToMonthlyExpenses(YearMonth month) {
        return redirect(month) + "#monthly-expenses";
    }

    private YearMonth parseMonth(String period, Model model) {
        try {
            return period == null ? YearMonth.now(clock) : YearMonth.parse(period);
        } catch (RuntimeException exception) {
            model.addAttribute("periodError", "El mes seleccionado no es válido.");
            return YearMonth.now(clock);
        }
    }

    private YearMonth parseMonth(String period, RedirectAttributes attributes) {
        try {
            return YearMonth.parse(period);
        } catch (RuntimeException exception) {
            attributes.addFlashAttribute("errorMessage", "El mes seleccionado no es válido.");
            return YearMonth.now(clock);
        }
    }
}
