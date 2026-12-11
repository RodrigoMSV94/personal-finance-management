package com.personalfinancemanagement.presentation.store;

import com.personalfinancemanagement.application.port.StorePort.StoreOption;
import com.personalfinancemanagement.application.store.StoreService;
import com.personalfinancemanagement.infrastructure.security.AuthenticatedUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/stores")
public class StoreController {
    private final StoreService storeService;

    public StoreController(StoreService storeService) {
        this.storeService = storeService;
    }

    @GetMapping
    public String list() {
        return "redirect:/lista-mensual";
    }

    @PostMapping
    public String create(@AuthenticationPrincipal AuthenticatedUser user, @RequestParam String name,
                         @RequestParam(required = false) String period,
                         @RequestParam(required = false) String returnTo,
                         RedirectAttributes attributes) {
        try {
            storeService.create(user.id(), name);
            attributes.addFlashAttribute("successMessage", "Tienda añadida.");
        } catch (IllegalArgumentException exception) {
            attributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return shoppingRedirect(returnTo, period);
    }

    @PostMapping("/{id}")
    public String rename(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id,
                         @RequestParam String name, @RequestParam(required = false) String period,
                         @RequestParam(required = false) String returnTo, RedirectAttributes attributes) {
        try {
            StoreOption store = storeService.rename(user.id(), id, name).orElse(null);
            attributes.addFlashAttribute(store == null ? "errorMessage" : "successMessage",
                    store == null ? "No se encontró la tienda." : "Nombre de tienda actualizado.");
        } catch (IllegalArgumentException exception) {
            attributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return shoppingRedirect(returnTo, period);
    }

    @PostMapping("/{id}/deactivate")
    public String deactivate(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id,
                             @RequestParam(required = false) String period,
                             @RequestParam(required = false) String returnTo, RedirectAttributes attributes) {
        if (storeService.deactivate(user.id(), id)) {
            attributes.addFlashAttribute("successMessage", "Tienda desactivada. No aparecerá en nuevas listas.");
        } else {
            attributes.addFlashAttribute("errorMessage", "No se encontró la tienda.");
        }
        return shoppingRedirect(returnTo, period);
    }

    private String shoppingRedirect(String returnTo, String period) {
        if ("shopping".equals(returnTo) && period != null) {
            return "redirect:/lista-mensual?period=" + period + "#stores-panel";
        }
        return "redirect:/lista-mensual";
    }
}
