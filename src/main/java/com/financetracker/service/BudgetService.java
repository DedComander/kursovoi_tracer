package com.financetracker.service;

import com.financetracker.dto.BudgetForm;
import com.financetracker.dto.BudgetView;
import com.financetracker.exception.BusinessException;
import com.financetracker.model.Budget;
import com.financetracker.model.Category;
import com.financetracker.model.User;
import com.financetracker.model.enums.BudgetPeriod;
import com.financetracker.model.enums.CategoryType;
import com.financetracker.model.enums.TransactionType;
import com.financetracker.repository.BudgetRepository;
import com.financetracker.repository.CategoryRepository;
import com.financetracker.repository.TransactionRepository;
import com.financetracker.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final CurrencyService currencyService;

    public BudgetService(BudgetRepository budgetRepository,
                         CategoryRepository categoryRepository,
                         UserRepository userRepository,
                         TransactionRepository transactionRepository,
                         CurrencyService currencyService) {
        this.budgetRepository = budgetRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
        this.currencyService = currencyService;
    }

    /** Активные лимиты вместе с израсходованным по каждой категории за текущий месяц. */
    @Transactional(readOnly = true)
    public List<BudgetView> getActiveWithSpent(Integer userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException("Пользователь не найден"));
        List<Budget> budgets = budgetRepository.findByUserIdAndActiveTrueOrderByIdAsc(userId);

        LocalDate from = LocalDate.now().withDayOfMonth(1);
        LocalDate to = LocalDate.now();
        Map<Integer, BigDecimal> spentByCategory = new HashMap<>();
        for (Object[] row : transactionRepository.sumExpensesByCategory(userId, TransactionType.EXPENSE, from, to)) {
            spentByCategory.put((Integer) row[0], (BigDecimal) row[1]);
        }

        return budgets.stream()
                .map(b -> toView(b, spentByCategory.getOrDefault(
                        b.getCategory().getId(), BigDecimal.ZERO), user, to))
                .toList();
    }

    /** Переводит расходы из базовой валюты в валюту лимита для корректного сравнения. */
    private BudgetView toView(Budget budget, BigDecimal spentBase, User user, LocalDate date) {
        BigDecimal spent = currencyService.convert(
                spentBase, user.getBaseCurrency(), budget.getCurrency(), date);
        return new BudgetView(budget, spent);
    }

    @Transactional
    public Budget create(Integer userId, BudgetForm form) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException("Пользователь не найден"));

        Category category = categoryRepository.findById(form.getCategoryId())
                .orElseThrow(() -> new BusinessException("Категория не найдена"));

        // лимит имеет смысл только для категорий расходов
        if (category.getType() != CategoryType.EXPENSE) {
            throw new BusinessException("Лимит можно задать только на категорию расходов");
        }
        // категория должна быть системной или принадлежать пользователю
        if (!category.isSystem() && (category.getUser() == null
                || !category.getUser().getId().equals(userId))) {
            throw new BusinessException("Категория недоступна");
        }
        // один активный лимит на категорию
        if (budgetRepository.existsByUserIdAndCategoryIdAndActiveTrue(userId, form.getCategoryId())) {
            throw new BusinessException("На эту категорию уже задан активный лимит");
        }

        Budget budget = new Budget();
        budget.setUser(user);
        budget.setCategory(category);
        budget.setLimitAmount(form.getLimitAmount().setScale(2));
        budget.setCurrency(form.getCurrency());
        budget.setPeriod(BudgetPeriod.MONTHLY);
        budget.setActive(true);
        return budgetRepository.save(budget);
    }

    /** Лимит не удаляется физически, а помечается неактивным (мягкое удаление). */
    @Transactional
    public void deactivate(Integer userId, Integer budgetId) {
        Budget budget = budgetRepository.findByIdAndUserId(budgetId, userId)
                .orElseThrow(() -> new BusinessException("Лимит не найден"));
        budget.setActive(false);
    }
}
