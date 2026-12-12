package com.financetracker.controller;

import com.financetracker.dto.BudgetForm;
import com.financetracker.exception.BusinessException;
import com.financetracker.model.User;
import com.financetracker.model.enums.CategoryType;
import com.financetracker.model.enums.Currency;
import com.financetracker.repository.CategoryRepository;
import com.financetracker.service.BudgetService;
import com.financetracker.service.UserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
public class BudgetController {

    private final UserService userService;
    private final BudgetService budgetService;
    private final CategoryRepository categoryRepository;

    public BudgetController(UserService userService,
                            BudgetService budgetService,
                            CategoryRepository categoryRepository) {
        this.userService = userService;
        this.budgetService = budgetService;
        this.categoryRepository = categoryRepository;
    }

    @GetMapping("/budgets")
    public String budgets(Principal principal, Model model) {
        model.addAttribute("form", new BudgetForm());
        fillBudgetsModel(model, principal);
        return "budgets";
    }

    @PostMapping("/budgets")
    public String createBudget(@Valid @ModelAttribute("form") BudgetForm form,
                               BindingResult result,
                               Principal principal,
                               Model model,
                               RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                User user = userService.getByEmail(principal.getName());
                budgetService.create(user.getId(), form);
                redirect.addFlashAttribute("message", "Лимит установлен");
                return "redirect:/budgets";
            } catch (BusinessException e) {
                result.reject("business", e.getMessage());
            }
        }
        fillBudgetsModel(model, principal);
        return "budgets";
    }

    @PostMapping("/budgets/{id}/deactivate")
    public String deactivate(@PathVariable Integer id, Principal principal, RedirectAttributes redirect) {
        try {
            User user = userService.getByEmail(principal.getName());
            budgetService.deactivate(user.getId(), id);
            redirect.addFlashAttribute("message", "Лимит отключён");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/budgets";
    }

    private void fillBudgetsModel(Model model, Principal principal) {
        User user = userService.getByEmail(principal.getName());
        model.addAttribute("budgets", budgetService.getActiveWithSpent(user.getId()));
        // в форме лимита доступны только категории расходов
        model.addAttribute("expenseCategories", categoryRepository.findAvailable(user.getId()).stream()
                .filter(c -> c.getType() == CategoryType.EXPENSE)
                .toList());
        model.addAttribute("currencies", Currency.values());
    }
}
