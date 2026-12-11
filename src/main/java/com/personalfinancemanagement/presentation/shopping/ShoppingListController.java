package com.personalfinancemanagement.presentation.shopping;

import com.personalfinancemanagement.application.port.CategoryPort;
import com.personalfinancemanagement.application.port.StorePort.StoreOption;
import com.personalfinancemanagement.application.store.StoreService;
import com.personalfinancemanagement.application.shopping.ShoppingListItem;
import com.personalfinancemanagement.application.shopping.ShoppingListService;
import com.personalfinancemanagement.domain.movement.MovementType;
import com.personalfinancemanagement.infrastructure.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping({"/shopping-list", "/lista-mensual"})
public class ShoppingListController {
    private final ShoppingListService shoppingListService;
    private final CategoryPort categoryPort;
    private final StoreService storeService;
    private final Clock clock;

    public ShoppingListController(ShoppingListService shoppingListService, CategoryPort categoryPort,
                                  StoreService storeService, Clock clock) {
        this.shoppingListService = shoppingListService;
        this.categoryPort = categoryPort;
        this.storeService = storeService;
        this.clock = clock;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal AuthenticatedUser user,
                       @RequestParam(required = false) String period, Model model) {
        YearMonth month = parseMonth(period, model);
        model.addAttribute("selectedPeriod", month);
        model.addAttribute("items", shoppingListService.items(user.id(), month));
        model.addAttribute("itemForm", new ShoppingListItemForm());
        model.addAttribute("expenseCategories", categoryPort.activeFor(user.id(), MovementType.EXPENSE));
        model.addAttribute("stores", storeService.activeFor(user.id()));
        model.addAttribute("includePurchasedAsVariable", shoppingListService.includesPurchasedAsVariable(user.id(), month));
        model.addAttribute("purchasedTotal", shoppingListService.items(user.id(), month).stream()
                .filter(ShoppingListItem::purchased).map(ShoppingListItem::total)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        return "shopping/monthly-shopping-list";
    }

    @PostMapping("/items")
    public String add(@AuthenticationPrincipal AuthenticatedUser user,
                      @RequestParam String period,
                      @Valid @ModelAttribute("itemForm") ShoppingListItemForm form,
                      BindingResult bindingResult, Model model) {
        YearMonth month = parseMonth(period, model);
        if (bindingResult.hasErrors()) {
            model.addAttribute("selectedPeriod", month);
            model.addAttribute("items", shoppingListService.items(user.id(), month));
            model.addAttribute("expenseCategories", categoryPort.activeFor(user.id(), MovementType.EXPENSE));
            model.addAttribute("stores", storeService.activeFor(user.id()));
            model.addAttribute("includePurchasedAsVariable", shoppingListService.includesPurchasedAsVariable(user.id(), month));
            model.addAttribute("purchasedTotal", shoppingListService.items(user.id(), month).stream()
                    .filter(ShoppingListItem::purchased).map(ShoppingListItem::total)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            return "shopping/monthly-shopping-list";
        }
        shoppingListService.save(user.id(), month, form.toItem());
        return "redirect:/shopping-list?period=" + month;
    }

    @PostMapping("/import")
    public String importItems(@AuthenticationPrincipal AuthenticatedUser user,
                              @RequestParam String period,
                              @RequestParam String pastedItems,
                              RedirectAttributes attributes) {
        YearMonth month = parseMonth(period, attributes);
        try {
            List<ShoppingListItem> imported = parsePastedItems(pastedItems);
            shoppingListService.saveAll(user.id(), month, imported);
            attributes.addFlashAttribute("successMessage", "Se importaron " + imported.size() + " productos.");
        } catch (IllegalArgumentException exception) {
            attributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/shopping-list?period=" + month;
    }

    @PostMapping("/items/{id}")
    public String update(@AuthenticationPrincipal AuthenticatedUser user,
                         @PathVariable long id,
                         @RequestParam String period,
                         @Valid @ModelAttribute("itemForm") ShoppingListItemForm form,
                         BindingResult bindingResult, RedirectAttributes redirectAttributes) {
        YearMonth month = parseMonth(period, redirectAttributes);
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Revisa los datos del artículo e inténtalo de nuevo.");
            return "redirect:/shopping-list?period=" + month;
        }
        try {
            form.setId(id);
            shoppingListService.save(user.id(), month, form.toItem());
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/shopping-list?period=" + month;
    }

    @PostMapping("/items/{id}/delete")
    public String delete(@AuthenticationPrincipal AuthenticatedUser user,
                         @PathVariable long id,
                         @RequestParam String period,
                         RedirectAttributes redirectAttributes) {
        YearMonth month = parseMonth(period, redirectAttributes);
        if (!shoppingListService.delete(user.id(), id)) {
            redirectAttributes.addFlashAttribute("errorMessage", "No se encontró el artículo.");
        }
        return "redirect:/shopping-list?period=" + month;
    }

    @PostMapping("/register-purchases")
    public String registerPurchases(@AuthenticationPrincipal AuthenticatedUser user,
                                    @RequestParam String period,
                                    @RequestParam long categoryId,
                                    RedirectAttributes redirectAttributes) {
        YearMonth month = parseMonth(period, redirectAttributes);
        try {
            int count = shoppingListService.registerPurchased(user.id(), month, categoryId);
            redirectAttributes.addFlashAttribute(count == 0 ? "errorMessage" : "successMessage",
                    count == 0 ? "Marca como comprados artículos con precio y cantidad para registrarlos." :
                            "Se registraron " + count + " artículos como gastos.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/shopping-list?period=" + month;
    }

    @PostMapping("/include-purchased")
    public String includePurchased(@AuthenticationPrincipal AuthenticatedUser user,
                                   @RequestParam String period,
                                   @RequestParam long categoryId,
                                   @RequestParam(defaultValue = "false") boolean include,
                                   RedirectAttributes redirectAttributes) {
        YearMonth month = parseMonth(period, redirectAttributes);
        try {
            shoppingListService.setIncludePurchasedAsVariable(user.id(), month, categoryId, include);
            redirectAttributes.addFlashAttribute("successMessage",
                    include ? "El total comprado se suma al gasto variable del mes." :
                            "La suma automática se desactivó; los artículos registrados por separado se mantienen.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/lista-mensual?period=" + month;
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

    private List<ShoppingListItem> parsePastedItems(String pastedItems) {
        if (pastedItems == null || pastedItems.isBlank() || pastedItems.length() > 100_000) {
            throw new IllegalArgumentException("Pega una lista de productos (máximo 100.000 caracteres).");
        }
        List<ShoppingListItem> result = new ArrayList<>();
        String[] lines = pastedItems.split("\\R");
        if (lines.length > 501) {
            throw new IllegalArgumentException("Puedes importar hasta 500 productos a la vez.");
        }
        for (int index = 0; index < lines.length; index++) {
            String line = lines[index];
            if (line.isBlank()) {
                continue;
            }
            String[] columns = line.split("\\t", -1);
            if (index == 0 && columns[0].trim().equalsIgnoreCase("producto")) {
                continue;
            }
            if (columns.length < 2 || columns.length > 6 || columns[0].isBlank()) {
                throw new IllegalArgumentException("La fila " + (index + 1) +
                        " debe tener: Producto, Cantidad, Precio por unidad, Total, Tienda y Observaciones.");
            }
            try {
                String name = columns[0].trim();
                BigDecimal quantity = parseDecimal(columns[1], false);
                BigDecimal unitPrice = columns.length < 3 || columns[2].isBlank()
                        ? null : parseDecimal(columns[2], true);
                String store = columns.length > 4 ? columns[4].trim() : null;
                String notes = columns.length > 5 ? columns[5].trim() : null;
                if (name.length() > 120 || quantity.signum() < 0 ||
                        (unitPrice != null && unitPrice.signum() < 0) ||
                        quantity.scale() > 3 || (unitPrice != null && unitPrice.scale() > 2) ||
                        (store != null && store.length() > 120) || (notes != null && notes.length() > 500)) {
                    throw new IllegalArgumentException();
                }
                result.add(new ShoppingListItem(null, name, quantity, unitPrice, store, notes, false, null));
            } catch (RuntimeException exception) {
                throw new IllegalArgumentException("No se pudieron leer los datos de la fila " + (index + 1) +
                        ". Revisa el producto, la cantidad y el precio por unidad.");
            }
        }
        if (result.isEmpty()) {
            throw new IllegalArgumentException("No se encontraron filas de productos para importar.");
        }
        return result;
    }

    private BigDecimal parseDecimal(String value, boolean allowCurrency) {
        String normalized = allowCurrency ? value.replace("€", "").replaceAll("\\s", "") : value.trim();
        if (normalized.contains(",")) {
            normalized = normalized.replace(".", "").replace(",", ".");
        }
        return new BigDecimal(normalized);
    }
}
