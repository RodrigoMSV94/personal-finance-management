package com.personalfinancemanagement.presentation;

import com.personalfinancemanagement.application.fixedexpense.FixedExpenseDraft;
import com.personalfinancemanagement.application.fixedexpense.FixedExpenseService;
import com.personalfinancemanagement.application.port.CategoryPort;
import com.personalfinancemanagement.application.shopping.ShoppingListItem;
import com.personalfinancemanagement.application.shopping.ShoppingListService;
import com.personalfinancemanagement.domain.movement.ExpenseType;
import com.personalfinancemanagement.domain.movement.MovementType;
import com.personalfinancemanagement.domain.movement.PaymentMethod;
import com.personalfinancemanagement.infrastructure.security.AuthenticatedUser;
import com.personalfinancemanagement.presentation.fixedexpense.FixedExpenseForm;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.YearMonth;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

@Controller
public class MonthlyPlanningController {
    private final FixedExpenseService fixedExpenseService;
    private final CategoryPort categoryPort;
    private final ShoppingListService shoppingListService;
    private final Clock clock;

    public MonthlyPlanningController(FixedExpenseService fixedExpenseService, CategoryPort categoryPort,
                                     ShoppingListService shoppingListService, Clock clock) {
        this.fixedExpenseService = fixedExpenseService;
        this.categoryPort = categoryPort;
        this.shoppingListService = shoppingListService;
        this.clock = clock;
    }

    @GetMapping("/lienzo")
    public String canvas(@AuthenticationPrincipal AuthenticatedUser user,
                         @RequestParam(required = false) String period,
                         @RequestParam(required = false) Integer selectedMonth,
                         @RequestParam(required = false) Integer year, Model model) {
        YearMonth selectedPeriod = parseMonth(period, model);
        int selectedYear = year == null ? selectedPeriod.getYear() : year;
        if (selectedYear < 2000 || selectedYear > 2200) {
            selectedYear = selectedPeriod.getYear();
            model.addAttribute("periodError", "El año seleccionado no es válido.");
        }
        if (selectedMonth != null && (selectedMonth < 1 || selectedMonth > 12)) {
            model.addAttribute("periodError", "El mes seleccionado no es válido.");
        } else if (selectedMonth != null) {
            selectedPeriod = YearMonth.of(selectedYear, selectedMonth);
        } else {
            selectedPeriod = YearMonth.of(selectedYear, selectedPeriod.getMonthValue());
        }
        List<FixedExpenseDraft> drafts = fixedExpenseService.drafts(user.id(), selectedPeriod);
        List<ShoppingListItem> shoppingItems = shoppingListService.items(user.id(), selectedPeriod);
        boolean includeShopping = shoppingListService.includesPurchasedAsVariable(user.id(), selectedPeriod);
        BigDecimal shoppingTotal = includeShopping
                ? shoppingItems.stream().filter(ShoppingListItem::purchased)
                    .filter(item -> item.movementId() == null).map(ShoppingListItem::total)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                : BigDecimal.ZERO;
        BigDecimal income = sum(drafts, MovementType.INCOME, null);
        BigDecimal fixed = sum(drafts, MovementType.EXPENSE, ExpenseType.FIXED);
        BigDecimal variable = sum(drafts, MovementType.EXPENSE, ExpenseType.VARIABLE).add(shoppingTotal);
        BigDecimal cash = sumByPayment(drafts, PaymentMethod.CASH);
        BigDecimal cards = sumNonCashExpenses(drafts).add(shoppingTotal);
        BigDecimal expenses = fixed.add(variable);
        BigDecimal balance = income.subtract(expenses);

        model.addAttribute("selectedPeriod", selectedPeriod);
        model.addAttribute("drafts", drafts);
        model.addAttribute("incomeCategories", categoryPort.activeFor(user.id(), MovementType.INCOME));
        model.addAttribute("expenseCategories", categoryPort.activeFor(user.id(), MovementType.EXPENSE));
        model.addAttribute("draftForm", new FixedExpenseForm());
        model.addAttribute("incomeTotal", income);
        model.addAttribute("fixedTotal", fixed);
        model.addAttribute("variableTotal", variable);
        model.addAttribute("totalExpenses", expenses);
        model.addAttribute("cashTotal", cash);
        model.addAttribute("cardTotal", cards);
        model.addAttribute("balance", balance);
        model.addAttribute("availablePercent", income.signum() == 0 ? BigDecimal.ZERO :
                balance.multiply(new BigDecimal("100")).divide(income, 2, java.math.RoundingMode.HALF_UP));
        model.addAttribute("shoppingIncluded", includeShopping);
        model.addAttribute("shoppingTotal", shoppingTotal);
        model.addAttribute("monthOptions", java.util.Arrays.stream(Month.values())
                .map(value -> new MonthOption(value.getValue(),
                        value.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("es-ES"))))
                .toList());
        model.addAttribute("yearOptions", IntStream.rangeClosed(Math.max(2000, selectedYear - 5),
                Math.min(2200, selectedYear + 1)).boxed().toList());
        return "fixed-expenses/monthly-canvas";
    }

    @GetMapping("/gastos-fijos")
    public String fixedData(@AuthenticationPrincipal AuthenticatedUser user,
                            @RequestParam(required = false) String period,
                            @RequestParam(required = false, defaultValue = "ALL") String filter, Model model) {
        var allTemplates = fixedExpenseService.allTemplates(user.id());
        MovementType movementFilter = switch (filter.toUpperCase(Locale.ROOT)) {
            case "EXPENSE" -> MovementType.EXPENSE;
            case "INCOME" -> MovementType.INCOME;
            case "ALL" -> null;
            default -> {
                model.addAttribute("errorMessage", "El filtro seleccionado no es válido.");
                yield null;
            }
        };
        var templates = allTemplates.stream()
                .filter(template -> movementFilter == null || template.movementType() == movementFilter)
                .toList();
        model.addAttribute("templates", templates);
        model.addAttribute("templateFilter", movementFilter == null ? "ALL" : movementFilter.name());
        model.addAttribute("templateExpenseCount", allTemplates.stream()
                .filter(template -> template.movementType() == MovementType.EXPENSE).count());
        model.addAttribute("templateIncomeCount", allTemplates.stream()
                .filter(template -> template.movementType() == MovementType.INCOME).count());
        model.addAttribute("templateExpenseTotal", allTemplates.stream()
                .filter(template -> template.active() && template.movementType() == MovementType.EXPENSE)
                .map(template -> template.amount()).reduce(BigDecimal.ZERO, BigDecimal::add));
        model.addAttribute("templateIncomeTotal", allTemplates.stream()
                .filter(template -> template.active() && template.movementType() == MovementType.INCOME)
                .map(template -> template.amount()).reduce(BigDecimal.ZERO, BigDecimal::add));
        model.addAttribute("templateForm", new FixedExpenseForm());
        model.addAttribute("incomeCategories", categoryPort.activeFor(user.id(), MovementType.INCOME));
        model.addAttribute("expenseCategories", categoryPort.activeFor(user.id(), MovementType.EXPENSE));
        YearMonth month = parseMonth(period, model);
        model.addAttribute("selectedPeriod", month);
        return "fixed-expenses/recurring-data";
    }

    @PostMapping("/lienzo/variables")
    public String addVariable(@AuthenticationPrincipal AuthenticatedUser user,
                              @RequestParam String period,
                              @Valid @ModelAttribute("draftForm") FixedExpenseForm form,
                              BindingResult result, RedirectAttributes attributes) {
        YearMonth month = parseMonth(period, attributes);
        if (result.hasErrors()) {
            attributes.addFlashAttribute("errorMessage", "Revisa el concepto, importe y categoría del gasto.");
            return redirectCanvas(month);
        }
        try {
            fixedExpenseService.createDraft(user.id(), month, new FixedExpenseDraft(null, null, form.getDescription(),
                    form.getAmount(), form.getCategoryId(), MovementType.EXPENSE, ExpenseType.VARIABLE,
                    form.getPaymentMethod(), form.getNotes(), null));
            attributes.addFlashAttribute("successMessage", "Gasto variable añadido al lienzo.");
        } catch (IllegalArgumentException exception) {
            attributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return redirectCanvas(month);
    }

    @PostMapping("/lienzo/incomes")
    public String addIncome(@AuthenticationPrincipal AuthenticatedUser user,
                            @RequestParam String period,
                            @Valid @ModelAttribute("draftForm") FixedExpenseForm form,
                            BindingResult result, RedirectAttributes attributes) {
        YearMonth month = parseMonth(period, attributes);
        if (result.hasErrors()) {
            attributes.addFlashAttribute("errorMessage", "Revisa el concepto, importe y categoría del ingreso.");
            return redirectCanvas(month);
        }
        try {
            fixedExpenseService.createDraft(user.id(), month, new FixedExpenseDraft(null, null, form.getDescription(),
                    form.getAmount(), form.getCategoryId(), MovementType.INCOME, null,
                    null, form.getNotes(), null));
            attributes.addFlashAttribute("successMessage", "Ingreso añadido al lienzo.");
        } catch (IllegalArgumentException exception) {
            attributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return redirectCanvas(month);
    }

    @PostMapping("/gastos-fijos/apply")
    public String applySelectedTemplates(@AuthenticationPrincipal AuthenticatedUser user,
                                         @RequestParam String period,
                                         @RequestParam List<Long> templateIds,
                                         @RequestParam(required = false) List<Long> selectedTemplateIds,
                                         @RequestParam List<BigDecimal> amounts,
                                         RedirectAttributes attributes) {
        YearMonth month = parseMonth(period, attributes);
        var templates = fixedExpenseService.templates(user.id());
        int created = 0;
        try {
            if (selectedTemplateIds != null) {
                for (Long templateId : selectedTemplateIds) {
                    int index = templateIds.indexOf(templateId);
                    var template = templates.stream().filter(item -> item.id().equals(templateId) && item.active()).findFirst()
                            .orElseThrow(() -> new IllegalArgumentException("Uno de los datos fijos ya no está disponible."));
                    if (index < 0 || index >= amounts.size() || amounts.get(index) == null
                            || amounts.get(index).signum() < 0) {
                        throw new IllegalArgumentException("Revisa los importes de los gastos seleccionados.");
                    }
                    fixedExpenseService.createDraft(user.id(), month, new FixedExpenseDraft(null, template.id(),
                            template.description(), amounts.get(index), template.categoryId(), template.movementType(),
                            template.expenseType(), template.paymentMethod(), template.notes(), null));
                    created++;
                }
            }
            attributes.addFlashAttribute(created == 0 ? "errorMessage" : "successMessage",
                    created == 0 ? "Selecciona al menos un dato fijo para este mes."
                            : "Se añadieron " + created + " datos fijos al lienzo.");
        } catch (IllegalArgumentException exception) {
            attributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/gastos-fijos?period=" + month;
    }

    public record MonthOption(int value, String label) {}

    private BigDecimal sum(List<FixedExpenseDraft> drafts, MovementType type, ExpenseType expenseType) {
        return drafts.stream().filter(draft -> draft.movementType() == type)
                .filter(draft -> expenseType == null || draft.expenseType() == expenseType)
                .map(FixedExpenseDraft::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal sumByPayment(List<FixedExpenseDraft> drafts, PaymentMethod method) {
        return drafts.stream().filter(draft -> draft.movementType() == MovementType.EXPENSE)
                .filter(draft -> draft.paymentMethod() == method)
                .map(FixedExpenseDraft::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal sumNonCashExpenses(List<FixedExpenseDraft> drafts) {
        return drafts.stream().filter(draft -> draft.movementType() == MovementType.EXPENSE)
                .filter(draft -> draft.paymentMethod() != null && draft.paymentMethod() != PaymentMethod.CASH)
                .map(FixedExpenseDraft::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private String redirectCanvas(YearMonth month) {
        return "redirect:/lienzo?period=" + month;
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
}
