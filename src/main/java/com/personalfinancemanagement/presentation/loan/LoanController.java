package com.personalfinancemanagement.presentation.loan;

import com.personalfinancemanagement.application.loan.LoanEntry;
import com.personalfinancemanagement.application.loan.LoanService;
import com.personalfinancemanagement.domain.loan.LoanDirection;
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
import java.util.Arrays;
import java.math.BigDecimal;

@Controller
@RequestMapping({"/loans", "/prestamos"})
public class LoanController {
    private final LoanService loanService;
    private final Clock clock;

    public LoanController(LoanService loanService, Clock clock) {
        this.loanService = loanService;
        this.clock = clock;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal AuthenticatedUser user, Model model) {
        var loans = loanService.loansForUser(user.id());
        BigDecimal lentTotal = loans.stream()
                .filter(item -> item.direction() == LoanDirection.LENT && !item.settled())
                .map(LoanEntry::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal borrowedTotal = loans.stream()
                .filter(item -> item.direction() == LoanDirection.BORROWED && !item.settled())
                .map(LoanEntry::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        model.addAttribute("loans", loans);
        model.addAttribute("lentLoans", loans.stream().filter(item -> item.direction() == LoanDirection.LENT).toList());
        model.addAttribute("borrowedLoans", loans.stream().filter(item -> item.direction() == LoanDirection.BORROWED).toList());
        model.addAttribute("lentTotal", lentTotal);
        model.addAttribute("borrowedTotal", borrowedTotal);
        model.addAttribute("netLoanBalance", lentTotal.subtract(borrowedTotal));
        LoanForm form = new LoanForm();
        form.setLoanDate(LocalDate.now(clock));
        model.addAttribute("loanForm", form);
        model.addAttribute("loanDirections", Arrays.asList(LoanDirection.values()));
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
                form.getAmount(), form.getInstallments(), form.getLoanDate(), form.getNotes(), false);
    }

    @PostMapping("/{id}/settle")
    public String settle(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable long id,
                         RedirectAttributes attributes) {
        try {
            LoanEntry loan = loanService.loansForUser(user.id()).stream()
                    .filter(item -> item.id() == id).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("No se encontró el préstamo."));
            if (!loan.settled()) {
                loanService.save(user.id(), new LoanEntry(loan.id(), loan.direction(), loan.personName(),
                        loan.description(), loan.amount(), loan.installments(), loan.loanDate(), loan.notes(), true));
            }
            attributes.addFlashAttribute("successMessage", "Préstamo marcado como saldado o devuelto.");
        } catch (IllegalArgumentException exception) {
            attributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/prestamos";
    }
}
