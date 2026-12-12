package com.financetracker.service;

import com.financetracker.dto.TransactionForm;
import com.financetracker.exception.BusinessException;
import com.financetracker.model.Account;
import com.financetracker.model.Category;
import com.financetracker.model.Transaction;
import com.financetracker.model.User;
import com.financetracker.model.enums.CategoryType;
import com.financetracker.model.enums.TransactionType;
import com.financetracker.repository.AccountRepository;
import com.financetracker.repository.CategoryRepository;
import com.financetracker.repository.TransactionRepository;
import com.financetracker.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final CurrencyService currencyService;

    public TransactionService(TransactionRepository transactionRepository,
                              AccountRepository accountRepository,
                              CategoryRepository categoryRepository,
                              UserRepository userRepository,
                              CurrencyService currencyService) {
        this.transactionRepository = transactionRepository;
        this.accountRepository = accountRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.currencyService = currencyService;
    }

    @Transactional(readOnly = true)
    public List<Transaction> recent(Integer userId, int limit) {
        return limit <= 10
                ? transactionRepository.findTop10ByUserIdOrderByDateDescIdDesc(userId)
                : transactionRepository.findTop100ByUserIdOrderByDateDescIdDesc(userId);
    }

    /** Доходы и расходы за текущий месяц в базовой валюте: [0] = доходы, [1] = расходы. */
    @Transactional(readOnly = true)
    public BigDecimal[] monthTotals(Integer userId) {
        LocalDate today = LocalDate.now();
        List<Transaction> list = transactionRepository.findByUserIdAndDateBetween(
                userId, today.withDayOfMonth(1), today.withDayOfMonth(today.lengthOfMonth()));
        BigDecimal income = BigDecimal.ZERO;
        BigDecimal expense = BigDecimal.ZERO;
        for (Transaction t : list) {
            if (t.getType() == TransactionType.INCOME) {
                income = income.add(t.getAmountBase());
            } else if (t.getType() == TransactionType.EXPENSE) {
                expense = expense.add(t.getAmountBase());
            }
        }
        return new BigDecimal[]{income, expense};
    }

    /** БП2, БП3: пересчёт в базовую валюту и автоматическое изменение баланса счёта. */
    @Transactional
    public Transaction add(Integer userId, TransactionForm form) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException("Пользователь не найден"));

        // НФ2: счёт должен принадлежать этому пользователю
        Account account = accountRepository.findByIdAndUserId(form.getAccountId(), userId)
                .orElseThrow(() -> new BusinessException("Счёт не найден"));
        if (!account.isActive()) {
            throw new BusinessException("Счёт закрыт");
        }

        Category category = categoryRepository.findById(form.getCategoryId())
                .orElseThrow(() -> new BusinessException("Категория не найдена"));
        boolean own = category.getUser() != null && category.getUser().getId().equals(userId);
        if (!category.isSystem() && !own) {
            throw new BusinessException("Категория недоступна");
        }
        // тип операции определяется типом категории (доход / расход)
        TransactionType type = category.getType() == CategoryType.INCOME
                ? TransactionType.INCOME : TransactionType.EXPENSE;

        BigDecimal amount = form.getAmount().setScale(2, RoundingMode.HALF_UP);
        if (type == TransactionType.EXPENSE && account.getBalance().compareTo(amount) < 0) {
            throw new BusinessException("Недостаточно средств на счёте «" + account.getName() + "»");
        }

        BigDecimal rate = currencyService.rate(account.getCurrency(), user.getBaseCurrency(), form.getDate());
        BigDecimal amountBase = amount.multiply(rate).setScale(2, RoundingMode.HALF_UP);
        if (amountBase.signum() == 0) {
            amountBase = new BigDecimal("0.01");
        }

        Transaction t = new Transaction();
        t.setUser(user);
        t.setAccount(account);
        t.setCategory(category);
        t.setType(type);
        t.setAmount(amount);
        t.setCurrency(account.getCurrency());
        t.setAmountBase(amountBase);
        t.setExchangeRate(rate);
        t.setDescription(form.getDescription() == null || form.getDescription().isBlank()
                ? null : form.getDescription().trim());
        t.setDate(form.getDate());

        account.setBalance(type == TransactionType.INCOME
                ? account.getBalance().add(amount)
                : account.getBalance().subtract(amount));

        return transactionRepository.save(t);
    }

    /** Удаление операции с откатом баланса счёта. */
    @Transactional
    public void delete(Integer userId, Integer transactionId) {
        Transaction t = transactionRepository.findByIdAndUserId(transactionId, userId)
                .orElseThrow(() -> new BusinessException("Операция не найдена"));
        Account account = t.getAccount();
        BigDecimal newBalance = t.getType() == TransactionType.INCOME
                ? account.getBalance().subtract(t.getAmount())
                : account.getBalance().add(t.getAmount());
        if (newBalance.signum() < 0) {
            throw new BusinessException("Нельзя удалить: баланс счёта «" + account.getName() + "» станет отрицательным");
        }
        account.setBalance(newBalance);
        transactionRepository.delete(t);
    }
}
