package com.financetracker.service;

import com.financetracker.dto.AccountForm;
import com.financetracker.exception.BusinessException;
import com.financetracker.model.Account;
import com.financetracker.model.User;
import com.financetracker.model.enums.Currency;
import com.financetracker.repository.AccountRepository;
import com.financetracker.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final CurrencyService currencyService;

    public AccountService(AccountRepository accountRepository,
                          UserRepository userRepository,
                          CurrencyService currencyService) {
        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
        this.currencyService = currencyService;
    }

    @Transactional(readOnly = true)
    public List<Account> getActive(Integer userId) {
        return accountRepository.findByUserIdAndActiveTrueOrderByIdAsc(userId);
    }

    @Transactional
    public Account create(Integer userId, AccountForm form) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException("Пользователь не найден"));
        String name = form.getName().trim();
        if (accountRepository.existsByUserIdAndNameIgnoreCaseAndActiveTrue(userId, name)) {
            throw new BusinessException("Счёт с названием «" + name + "» уже существует");
        }
        Account account = new Account();
        account.setUser(user);
        account.setName(name);
        account.setType(form.getType());
        account.setCurrency(form.getCurrency());
        account.setBalance(form.getBalance().setScale(2));
        return accountRepository.save(account);
    }

    /** Счёт не удаляется физически (на него ссылаются транзакции), а помечается неактивным. */
    @Transactional
    public void archive(Integer userId, Integer accountId) {
        Account account = accountRepository.findByIdAndUserId(accountId, userId)
                .orElseThrow(() -> new BusinessException("Счёт не найден"));
        account.setActive(false);
    }

    /** Суммарный баланс всех счетов в базовой валюте пользователя. */
    @Transactional(readOnly = true)
    public BigDecimal totalInBase(List<Account> accounts, Currency base) {
        BigDecimal total = BigDecimal.ZERO;
        for (Account a : accounts) {
            total = total.add(currencyService.convert(a.getBalance(), a.getCurrency(), base, LocalDate.now()));
        }
        return total;
    }
}
