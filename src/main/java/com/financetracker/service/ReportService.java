package com.financetracker.service;

import com.financetracker.dto.ReportPeriod;
import com.financetracker.dto.api.AccountResponse;
import com.financetracker.dto.api.BudgetResponse;
import com.financetracker.dto.api.CategoryExpense;
import com.financetracker.dto.api.ReportSummary;
import com.financetracker.dto.api.TransactionResponse;
import com.financetracker.model.Account;
import com.financetracker.model.Category;
import com.financetracker.model.Transaction;
import com.financetracker.model.User;
import com.financetracker.model.enums.TransactionType;
import com.financetracker.repository.CategoryRepository;
import com.financetracker.repository.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Сбор данных для REST API и будущего PDF-отчёта. */
@Service
public class ReportService {

    private final UserService userService;
    private final AccountService accountService;
    private final BudgetService budgetService;
    private final CurrencyService currencyService;
    private final TransactionRepository transactionRepository;
    private final CategoryRepository categoryRepository;

    public ReportService(UserService userService,
                         AccountService accountService,
                         BudgetService budgetService,
                         CurrencyService currencyService,
                         TransactionRepository transactionRepository,
                         CategoryRepository categoryRepository) {
        this.userService = userService;
        this.accountService = accountService;
        this.budgetService = budgetService;
        this.currencyService = currencyService;
        this.transactionRepository = transactionRepository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public ReportSummary summary(String email, ReportPeriod period) {
        User user = userService.getByEmail(email);
        List<Transaction> transactions = transactionRepository
                .findByUserIdAndDateBetweenOrderByDateDescIdDesc(
                        user.getId(), period.from(), period.to());

        BigDecimal income = sum(transactions, TransactionType.INCOME);
        BigDecimal expense = sum(transactions, TransactionType.EXPENSE);
        List<CategoryExpense> byCategory = categorize(transactions);

        List<Account> accounts = accountService.getActive(user.getId());
        BigDecimal balance = accountService.totalInBase(accounts, user.getBaseCurrency());

        return new ReportSummary(
                period.from(), period.to(), user.getBaseCurrency().name(),
                income, expense, balance, transactions.size(), byCategory);
    }

    /** Расходы по категориям за период — без расчёта баланса счетов (для дашборда). */
    @Transactional(readOnly = true)
    public List<CategoryExpense> expensesByCategory(String email, ReportPeriod period) {
        User user = userService.getByEmail(email);
        List<Transaction> transactions = transactionRepository
                .findByUserIdAndDateBetweenOrderByDateDescIdDesc(
                        user.getId(), period.from(), period.to());
        return categorize(transactions);
    }

    private List<CategoryExpense> categorize(List<Transaction> transactions) {
        Map<Integer, BigDecimal> totals = new LinkedHashMap<>();
        for (Transaction t : transactions) {
            if (t.getType() == TransactionType.EXPENSE && t.getCategory() != null) {
                totals.merge(t.getCategory().getId(), t.getAmountBase(), BigDecimal::add);
            }
        }

        Map<Integer, String> names = categoryRepository.findAllById(totals.keySet()).stream()
                .collect(Collectors.toMap(Category::getId, Category::getName));

        return totals.entrySet().stream()
                .map(e -> new CategoryExpense(
                        names.getOrDefault(e.getKey(), "Без категории"), e.getValue()))
                .sorted(Comparator.comparing(CategoryExpense::amount).reversed())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> accounts(String email) {
        User user = userService.getByEmail(email);
        LocalDate today = LocalDate.now();
        return accountService.getActive(user.getId()).stream()
                .map(a -> new AccountResponse(
                        a.getId(), a.getName(), a.getType().name(), a.getCurrency().name(),
                        a.getBalance(),
                        currencyService.convert(
                                a.getBalance(), a.getCurrency(), user.getBaseCurrency(), today)))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> transactions(String email, ReportPeriod period, int limit) {
        User user = userService.getByEmail(email);
        int size = Math.max(1, Math.min(limit, 200));
        return transactionRepository
                .findByUserIdAndDateBetweenOrderByDateDescIdDesc(
                        user.getId(), period.from(), period.to())
                .stream()
                .limit(size)
                .map(t -> new TransactionResponse(
                        t.getId(),
                        t.getDate(),
                        t.getType().name(),
                        t.getCategory() == null ? null : t.getCategory().getName(),
                        t.getAccount().getName(),
                        t.getAmount(),
                        t.getCurrency().name(),
                        t.getAmountBase(),
                        t.getDescription()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BudgetResponse> budgets(String email) {
        User user = userService.getByEmail(email);
        return budgetService.getActiveWithSpent(user.getId()).stream()
                .map(v -> new BudgetResponse(
                        v.getBudget().getId(),
                        v.getBudget().getCategory().getName(),
                        v.getBudget().getLimitAmount(),
                        v.getSpent(),
                        v.getBudget().getCurrency().name(),
                        v.isExceeded()))
                .toList();
    }

    private BigDecimal sum(List<Transaction> transactions, TransactionType type) {
        return transactions.stream()
                .filter(t -> t.getType() == type)
                .map(Transaction::getAmountBase)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}