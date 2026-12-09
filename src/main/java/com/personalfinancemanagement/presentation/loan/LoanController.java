package com.personalfinancemanagement.presentation.loan;

import com.personalfinancemanagement.application.loan.LoanEntry;
import com.personalfinancemanagement.application.loan.LoanService;
import com.personalfinancemanagement.infrastructure.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Clock;
import java.time.LocalDate;

@Controller
@RequestMapping("/loans")
public class LoanController {
    private final LoanService loanService;
    private final Clock clock;

    public LoanController(LoanService loanService, Clock clock) {
        this.loanService = loanService;
        this.clock = clock;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal AuthenticatedUser user, Model model) {
        model.addAttribute("loans", loanService.loansForUser(user.id()));
        LoanForm form = new LoanForm();
        form.setLoanDate(LocalDate.now(clock));
        model.addAttribute("loanForm", form);
        return "loans/list";
    }

    @PostMapping
    public String create(@AuthenticationPrincipal AuthenticatedUser user,
                         @Valid @ModelAttribute("loanForm") LoanForm form,
                         BindingResult result, RedirectAttributes attributes) {
        if (result.hasErrors()) {
            attributes.addFlashAttribute("errorMessage", "Revisa los datos del préstamo e inténtalo de nuevo.");
            return "redirect:/loans";
        }
        try {
            loanService.save(user.id(), toEntry(null, form));
            attributes.addFlashAttribute("successMessage", "Préstamo guardado.");
        } catch (IllegalArgumentException exception) {
            attributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/loans";
    }

    @PostMapping("/{id}")
    public String update(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id,
                         @Valid @ModelAttribute LoanForm form, BindingResult result,
                         RedirectAttributes attributes) {
        if (result.hasErrors()) {
            attributes.addFlashAttribute("errorMessage", "Revisa los datos del préstamo e inténtalo de nuevo.");
            return "redirect:/loans";
        }
        try {
            loanService.save(user.id(), toEntry(id, form));
            attributes.addFlashAttribute("successMessage", "Préstamo actualizado.");
        } catch (IllegalArgumentException exception) {
            attributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/loans";
    }

    private LoanEntry toEntry(Long id, LoanForm form) {
        return new LoanEntry(id, form.getDirection(), form.getPersonName(), form.getDescription(),
                form.getAmount(), form.getInstallments(), form.getLoanDate(), form.getNotes());
    }
}
