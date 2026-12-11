package com.personalfinancemanagement.presentation.account;

import com.personalfinancemanagement.application.account.UserRegistrationService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class AccountController {
    private final UserRegistrationService registrationService;

    public AccountController(UserRegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @GetMapping("/login")
    public String login(Model model) {
        model.addAttribute("registrationForm", new RegistrationForm());
        model.addAttribute("showRegister", false);
        return "account/access";
    }

    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("registrationForm", new RegistrationForm());
        model.addAttribute("showRegister", true);
        return "account/access";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute RegistrationForm registrationForm, BindingResult bindingResult,
                           Model model) {
        if (bindingResult.hasErrors()) {
            registrationForm.setPassword(null);
            model.addAttribute("showRegister", true);
            return "account/access";
        }
        try {
            registrationService.register(registrationForm.getEmail(), registrationForm.getPassword(), registrationForm.getDisplayName());
        } catch (IllegalArgumentException exception) {
            registrationForm.setPassword(null);
            bindingResult.rejectValue("email", "duplicate", exception.getMessage());
            model.addAttribute("showRegister", true);
            return "account/access";
        }
        return "redirect:/login?registered";
    }
}
