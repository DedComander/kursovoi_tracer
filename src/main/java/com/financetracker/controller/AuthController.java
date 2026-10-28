package com.financetracker.controller;

import com.financetracker.dto.RegisterForm;
import com.financetracker.service.UserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/")
    public String root() {
        return "redirect:/dashboard";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("form", new RegisterForm());
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegisterForm form,
                           BindingResult result,
                           Model model) {
        if (form.getEmail() != null && !result.hasFieldErrors("email")
                && userService.emailExists(form.getEmail())) {
            result.rejectValue("email", "exists", "Пользователь с таким e-mail уже зарегистрирован");
        }
        if (result.hasErrors()) {
                return "register";
        }
        userService.register(form);
        return "redirect:/login?registered";
    }
}
