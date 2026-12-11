package com.personalfinancemanagement.presentation.fixedexpense;

import com.personalfinancemanagement.application.fixedexpense.FixedExpenseDraft;
import com.personalfinancemanagement.application.fixedexpense.FixedExpenseService;
import com.personalfinancemanagement.application.fixedexpense.FixedExpenseTemplate;
import com.personalfinancemanagement.domain.movement.ExpenseType;
import com.personalfinancemanagement.domain.movement.MovementType;
import com.personalfinancemanagement.domain.movement.PaymentMethod;
import com.personalfinancemanagement.infrastructure.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Clock;
import java.time.YearMonth;

@Controller
@RequestMapping("/fixed-expenses")
public class FixedExpenseController {
    private final FixedExpenseService fixedExpenseService;
    private final Clock clock;

    public FixedExpenseController(FixedExpenseService fixedExpenseService, Clock clock) {
        this.fixedExpenseService = fixedExpenseService;
        this.clock = clock;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String period) {
        return period == null ? "redirect:/lienzo" : "redirect:/lienzo?period=" + period;
    }

    @GetMapping("/templates")
    public String templates() {
        return "redirect:/gastos-fijos";
    }

    @PostMapping("/templates")
    public String addTemplate(@AuthenticationPrincipal AuthenticatedUser user,
                              @Valid @ModelAttribute("templateForm") FixedExpenseForm form,
                              BindingResult result,
                              RedirectAttributes attributes) {
        if (result.hasErrors()) {
            attributes.addFlashAttribute("errorMessage", "Revisa los datos del ingreso o gasto fijo.");
            return "redirect:/gastos-fijos";
        }
        try {
            fixedExpenseService.saveTemplate(user.id(), toTemplate(null, form));
            attributes.addFlashAttribute("successMessage", "Dato fijo guardado para reutilizarlo en los meses que elijas.");
        } catch (IllegalArgumentException exception) {
            attributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/gastos-fijos";
    }

    @PostMapping("/templates/{id}")
    public String updateTemplate(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id,
                                 @Valid @ModelAttribute FixedExpenseForm form, BindingResult result,
                                 RedirectAttributes attributes) {
        if (result.hasErrors()) {
            attributes.addFlashAttribute("errorMessage", "Revisa los datos del ingreso o gasto fijo.");
            return "redirect:/gastos-fijos";
        }
        try {
            fixedExpenseService.saveTemplate(user.id(), toTemplate(id, form));
            attributes.addFlashAttribute("successMessage", "Dato fijo actualizado; los meses preparados no cambian.");
        } catch (IllegalArgumentException exception) {
            attributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/gastos-fijos";
    }

    @PostMapping("/templates/{id}/deactivate")
    public String deactivateTemplate(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id,
                                     RedirectAttributes attributes) {
        if (!fixedExpenseService.deactivateTemplate(user.id(), id)) {
            attributes.addFlashAttribute("errorMessage", "No se encontró el dato fijo.");
        } else {
            attributes.addFlashAttribute("successMessage", "Dato fijo desactivado; los meses anteriores se conservan.");
        }
        return "redirect:/gastos-fijos";
    }

    @PostMapping("/templates/{id}/activate")
    public String activateTemplate(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id,
                                   RedirectAttributes attributes) {
        if (!fixedExpenseService.activateTemplate(user.id(), id)) {
            attributes.addFlashAttribute("errorMessage", "No se encontró el dato fijo.");
        } else {
            attributes.addFlashAttribute("successMessage", "Dato fijo activado para futuras reutilizaciones.");
        }
        return "redirect:/gastos-fijos";
    }

    @PostMapping("/templates/{id}/delete")
    public String deleteTemplate(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id,
                                 RedirectAttributes attributes) {
        if (fixedExpenseService.deleteTemplate(user.id(), id)) {
            attributes.addFlashAttribute("successMessage",
                    "Dato fijo eliminado; los movimientos ya preparados se conservan.");
        } else {
            attributes.addFlashAttribute("errorMessage", "No se encontró el dato fijo.");
        }
        return "redirect:/gastos-fijos";
    }

    @PostMapping("/drafts/generate/{expenseType}")
    public String generateDrafts(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable ExpenseType expenseType,
                                 @RequestParam String period,
                                 @RequestParam(required = false, defaultValue = "") String returnTo,
                                 RedirectAttributes attributes) {
        YearMonth month = parseMonth(period, attributes);
        int created = fixedExpenseService.prepareDrafts(user.id(), month, MovementType.EXPENSE, expenseType);
        String label = expenseType == ExpenseType.FIXED ? "fijos" : "variables";
        attributes.addFlashAttribute(created == 0 ? "errorMessage" : "successMessage",
                created == 0 ? "No hay nuevos gastos " + label + " para copiar en este mes." :
                        "Se crearon " + created + " borradores de gastos " + label + "; revísalos antes de registrarlos.");
        return redirect(month, returnTo);
    }

    @PostMapping("/drafts/generate/income")
    public String generateFixedIncomeDrafts(@AuthenticationPrincipal AuthenticatedUser user,
                                            @RequestParam String period,
                                            @RequestParam(required = false, defaultValue = "") String returnTo,
                                            RedirectAttributes attributes) {
        YearMonth month = parseMonth(period, attributes);
        int created = fixedExpenseService.prepareDrafts(user.id(), month, MovementType.INCOME, null);
        attributes.addFlashAttribute(created == 0 ? "errorMessage" : "successMessage",
                created == 0 ? "No hay nuevos ingresos fijos para copiar en este mes." :
                        "Se prepararon " + created + " ingresos fijos para este mes.");
        return redirect(month, returnTo);
    }

    @PostMapping("/drafts/{id}")
    public String updateDraft(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id,
                              @Valid @ModelAttribute FixedExpenseForm form, BindingResult result,
                              @RequestParam String period,
                              @RequestParam(required = false, defaultValue = "") String returnTo,
                              RedirectAttributes attributes) {
        YearMonth month = parseMonth(period, attributes);
        if (result.hasErrors()) {
            attributes.addFlashAttribute("errorMessage", "Revisa los datos del borrador.");
            return redirect(month, returnTo);
        }
        try {
            fixedExpenseService.updateDraft(user.id(), id, new FixedExpenseDraft(id, null,
                    form.getDescription(), form.getAmount(), form.getCategoryId(), form.getMovementType(),
                    expenseTypeFor(form), paymentMethodFor(form), form.getNotes(), null));
            attributes.addFlashAttribute("successMessage", "Borrador actualizado.");
        } catch (IllegalArgumentException exception) {
            attributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return redirect(month, returnTo);
    }

    @PostMapping("/drafts/{id}/remove")
    public String removeDraft(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id,
                              @RequestParam String period,
                              @RequestParam(required = false, defaultValue = "") String returnTo,
                              RedirectAttributes attributes) {
        YearMonth month = parseMonth(period, attributes);
        if (fixedExpenseService.removeDraft(user.id(), id)) {
            attributes.addFlashAttribute("successMessage", "Movimiento quitado del mes; el registro financiero se conserva.");
        } else {
            attributes.addFlashAttribute("errorMessage", "No se encontró el gasto de este mes.");
        }
        return redirect(month, returnTo);
    }

    @PostMapping("/drafts/register-all")
    public String registerAllDrafts(@AuthenticationPrincipal AuthenticatedUser user, @RequestParam String period,
                                    @RequestParam(required = false, defaultValue = "") String returnTo,
                                    RedirectAttributes attributes) {
        YearMonth month = parseMonth(period, attributes);
        int registered = fixedExpenseService.registerAllDrafts(user.id(), month);
        attributes.addFlashAttribute(registered == 0 ? "errorMessage" : "successMessage",
                registered == 0 ? "No hay movimientos pendientes con un importe mayor que 0 €." :
                        "Se confirmaron " + registered + (registered == 1 ? " movimiento." : " movimientos."));
        return redirectToMonthlyExpenses(month, returnTo);
    }

    @PostMapping("/drafts/{id}/register")
    public String registerDraft(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id,
                                @Valid @ModelAttribute FixedExpenseForm form, BindingResult result,
                                @RequestParam String period,
                                @RequestParam(required = false, defaultValue = "") String returnTo,
                                RedirectAttributes attributes) {
        YearMonth month = parseMonth(period, attributes);
        if (result.hasErrors()) {
            attributes.addFlashAttribute("errorMessage", "Revisa los datos del gasto antes de confirmarlo.");
            return redirectToMonthlyExpenses(month, returnTo);
        }
        try {
            return fixedExpenseService.confirmDraft(user.id(), id, new FixedExpenseDraft(id, null,
                    form.getDescription(), form.getAmount(), form.getCategoryId(), form.getMovementType(),
                    expenseTypeFor(form), paymentMethodFor(form), form.getNotes(), null))
                    .map(draft -> {
                        attributes.addFlashAttribute(draft.movementId() == null ? "errorMessage" : "successMessage",
                                draft.movementId() == null ? "No se pudo registrar el movimiento." : "Movimiento registrado.");
                        return redirectToMonthlyExpenses(month, returnTo);
                    })
                    .orElseGet(() -> {
                        attributes.addFlashAttribute("errorMessage", "No se encontró el borrador.");
                        return redirectToMonthlyExpenses(month, returnTo);
                    });
        } catch (IllegalArgumentException exception) {
            attributes.addFlashAttribute("errorMessage", exception.getMessage());
            return redirectToMonthlyExpenses(month, returnTo);
        }
    }

    private FixedExpenseTemplate toTemplate(Long id, FixedExpenseForm form) {
        return new FixedExpenseTemplate(id, form.getDescription(), form.getAmount(),
                form.getCategoryId(), form.getMovementType(), expenseTypeFor(form),
                paymentMethodFor(form), form.getNotes(), true);
    }

    private ExpenseType expenseTypeFor(FixedExpenseForm form) {
        return form.getMovementType() == MovementType.EXPENSE ? form.getExpenseType() : null;
    }

    private PaymentMethod paymentMethodFor(FixedExpenseForm form) {
        return form.getMovementType() == MovementType.EXPENSE ? form.getPaymentMethod() : null;
    }

    private String redirect(YearMonth month) {
        return "redirect:/lienzo?period=" + month;
    }

    private String redirect(YearMonth month, String returnTo) {
        return "kronos".equals(returnTo) ? "redirect:/lienzo?period=" + month : redirect(month);
    }

    private String redirectToMonthlyExpenses(YearMonth month, String returnTo) {
        return redirect(month, returnTo);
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
