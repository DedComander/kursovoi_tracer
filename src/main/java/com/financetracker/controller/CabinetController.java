package com.financetracker.controller;

import com.financetracker.dto.AccountForm;
import com.financetracker.dto.CategoryBar;
import com.financetracker.dto.ReportPeriod;
import com.financetracker.dto.TransactionForm;
import com.financetracker.dto.api.CategoryExpense;
import com.financetracker.exception.BusinessException;
import com.financetracker.model.Account;
import com.financetracker.model.Transaction;
import com.financetracker.model.User;
import com.financetracker.model.enums.AccountType;
import com.financetracker.model.enums.Currency;
import com.financetracker.repository.CategoryRepository;
import com.financetracker.service.AccountService;
import com.financetracker.service.NotificationService;
import com.financetracker.service.ReportService;
import com.financetracker.service.TransactionService;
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

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.Principal;
import java.util.List;

@Controller
public class CabinetController {

    private final UserService userService;
    private final AccountService accountService;
    private final TransactionService transactionService;
    private final NotificationService notificationService;
    private final CategoryRepository categoryRepository;
    private final ReportService reportService;

    public CabinetController(UserService userService,
                             AccountService accountService,
                             TransactionService transactionService,
                             NotificationService notificationService,
                             CategoryRepository categoryRepository,
                             ReportService reportService) {
        this.userService = userService;
        this.accountService = accountService;
        this.transactionService = transactionService;
        this.notificationService = notificationService;
        this.categoryRepository = categoryRepository;
        this.reportService = reportService;
    }

    // ---------- главная страница кабинета ----------

    @GetMapping("/dashboard")
    public String dashboard(Principal principal, Model model) {
        User user = userService.getByEmail(principal.getName());
        List<Account> accounts = accountService.getActive(user.getId());
        model.addAttribute("baseCurrency", user.getBaseCurrency());
        model.addAttribute("accounts", accounts);
        try {
            model.addAttribute("total", accountService.totalInBase(accounts, user.getBaseCurrency()));
        } catch (BusinessException e) {
            model.addAttribute("rateError", e.getMessage());
        }
        BigDecimal[] totals = transactionService.monthTotals(user.getId());
        model.addAttribute("income", totals[0]);
        model.addAttribute("expense", totals[1]);
        model.addAttribute("recent", transactionService.recent(user.getId(), 10));
        model.addAttribute("categoryBars", categoryBars(principal.getName()));
        return "dashboard";
    }

    /** Расходы по категориям за текущий месяц — полоски внизу дашборда. */
    private List<CategoryBar> categoryBars(String email) {
        List<CategoryExpense> expenses = reportService
                .expensesByCategory(email, ReportPeriod.resolve(null, null));
        BigDecimal max = expenses.stream()
                .map(CategoryExpense::amount)
                .max(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);
        return expenses.stream()
                .map(e -> new CategoryBar(e.category(), e.amount(), percent(e.amount(), max)))
                .toList();
    }

    private int percent(BigDecimal amount, BigDecimal max) {
        if (max.signum() == 0) {
            return 0;
        }
        int value = amount.multiply(BigDecimal.valueOf(100))
                .divide(max, 0, RoundingMode.HALF_UP)
                .intValue();
        return Math.max(4, value);
    }

    // ---------- счета ----------

    @GetMapping("/accounts")
    public String accounts(Principal principal, Model model) {
        model.addAttribute("form", new AccountForm());
        fillAccountsModel(model, principal);
        return "accounts";
    }

    @PostMapping("/accounts")
    public String createAccount(@Valid @ModelAttribute("form") AccountForm form,
                                BindingResult result,
                                Principal principal,
                                Model model,
                                RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                User user = userService.getByEmail(principal.getName());
                accountService.create(user.getId(), form);
                redirect.addFlashAttribute("message", "Счёт добавлен");
                return "redirect:/accounts";
            } catch (BusinessException e) {
                result.reject("business", e.getMessage());
            }
        }
        fillAccountsModel(model, principal);
        return "accounts";
    }

    @PostMapping("/accounts/{id}/archive")
    public String archiveAccount(@PathVariable Integer id, Principal principal, RedirectAttributes redirect) {
        try {
            User user = userService.getByEmail(principal.getName());
            accountService.archive(user.getId(), id);
            redirect.addFlashAttribute("message", "Счёт закрыт");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/accounts";
    }

    private void fillAccountsModel(Model model, Principal principal) {
        User user = userService.getByEmail(principal.getName());
        model.addAttribute("accounts", accountService.getActive(user.getId()));
        model.addAttribute("accountTypes", AccountType.values());
        model.addAttribute("currencies", Currency.values());
    }

    // ---------- операции ----------

    @GetMapping("/transactions")
    public String transactions(Principal principal, Model model) {
        model.addAttribute("form", new TransactionForm());
        fillTransactionsModel(model, principal);
        return "transactions";
    }

    @PostMapping("/transactions")
    public String addTransaction(@Valid @ModelAttribute("form") TransactionForm form,
                                 BindingResult result,
                                 Principal principal,
                                 Model model,
                                 RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                User user = userService.getByEmail(principal.getName());
                Transaction transaction = transactionService.add(user.getId(), form);
                String warning = notificationService.checkBudgetExceeded(user.getId(), transaction);
                redirect.addFlashAttribute("message", "Операция добавлена, баланс счёта обновлён");
                if (warning != null) {
                    redirect.addFlashAttribute("warning", warning);
                }
                return "redirect:/transactions";
            } catch (BusinessException e) {
                result.reject("business", e.getMessage());
            }
        }
        fillTransactionsModel(model, principal);
        return "transactions";
    }

    @PostMapping("/transactions/{id}/delete")
    public String deleteTransaction(@PathVariable Integer id, Principal principal, RedirectAttributes redirect) {
        try {
            User user = userService.getByEmail(principal.getName());
            transactionService.delete(user.getId(), id);
            redirect.addFlashAttribute("message", "Операция удалена, баланс счёта пересчитан");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/transactions";
    }

    private void fillTransactionsModel(Model model, Principal principal) {
        User user = userService.getByEmail(principal.getName());
        model.addAttribute("baseCurrency", user.getBaseCurrency());
        model.addAttribute("accounts", accountService.getActive(user.getId()));
        model.addAttribute("categories", categoryRepository.findAvailable(user.getId()));
        model.addAttribute("transactions", transactionService.recent(user.getId(), 100));
    }
}
