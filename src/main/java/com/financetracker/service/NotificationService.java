package com.financetracker.service;

import com.financetracker.exception.BusinessException;
import com.financetracker.model.Budget;
import com.financetracker.model.Notification;
import com.financetracker.model.Transaction;
import com.financetracker.model.User;
import com.financetracker.model.enums.NotificationType;
import com.financetracker.model.enums.TransactionType;
import com.financetracker.repository.BudgetRepository;
import com.financetracker.repository.NotificationRepository;
import com.financetracker.repository.TransactionRepository;
import com.financetracker.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

import com.financetracker.event.BudgetExceededEvent;
import org.springframework.context.ApplicationEventPublisher;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final BudgetRepository budgetRepository;
    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;
    private final CurrencyService currencyService;
    private final ApplicationEventPublisher eventPublisher;

    public NotificationService(NotificationRepository notificationRepository,
                               BudgetRepository budgetRepository,
                               TransactionRepository transactionRepository,
                               UserRepository userRepository,
                               CurrencyService currencyService,
                               ApplicationEventPublisher eventPublisher) {
        this.notificationRepository = notificationRepository;
        this.budgetRepository = budgetRepository;
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
        this.currencyService = currencyService;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Проверяет месячный лимит после сохранения расхода.
     * Возвращает текст предупреждения либо null, если лимит не превышен.
     */
    @Transactional
    public String checkBudgetExceeded(Integer userId, Transaction transaction) {
        if (transaction.getType() != TransactionType.EXPENSE) {
            return null;
        }
        Budget budget = budgetRepository.findByUserIdAndCategoryIdAndActiveTrue(
                userId, transaction.getCategory().getId()).orElse(null);
        if (budget == null) {
            return null;
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException("Пользователь не найден"));
        return createNotificationIfExceeded(user, budget, transaction);
    }

    private String createNotificationIfExceeded(User user, Budget budget, Transaction transaction) {
        LocalDate date = transaction.getDate();
        LocalDate from = date.withDayOfMonth(1);
        LocalDate to = date.withDayOfMonth(date.lengthOfMonth());
        BigDecimal spentBase = transactionRepository.sumByUserCategoryTypeAndPeriod(
                user.getId(), budget.getCategory().getId(), TransactionType.EXPENSE, from, to);
        BigDecimal spent = currencyService.convert(
                spentBase, user.getBaseCurrency(), budget.getCurrency(), date);
        if (spent.compareTo(budget.getLimitAmount()) <= 0) {
            return null;
        }

        String message = "Превышен лимит по категории «" + budget.getCategory().getName()
                + "»: израсходовано " + money(spent) + " " + budget.getCurrency()
                + " при лимите " + money(budget.getLimitAmount()) + " " + budget.getCurrency();

        Notification notification = new Notification();
        notification.setUser(user);
        notification.setType(NotificationType.BUDGET_EXCEEDED);
        notification.setMessage(message);
        notification.setRelatedEntityId(budget.getId());
        notification.setRead(false);
        notificationRepository.save(notification);

        eventPublisher.publishEvent(new BudgetExceededEvent(
                user.getEmail(),
                user.getName(),
                budget.getCategory().getName(),
                spent,
                budget.getLimitAmount(),
                spent.subtract(budget.getLimitAmount()),
                budget.getCurrency(),
                periodLabel(date)
        ));
        return message;
    }

    private String periodLabel(LocalDate date) {
        String label = date.format(
                DateTimeFormatter.ofPattern("LLLL yyyy", Locale.forLanguageTag("ru")));
        return label.isEmpty()
                ? label
                : label.substring(0, 1).toUpperCase(Locale.forLanguageTag("ru")) + label.substring(1);
    }

    @Transactional(readOnly = true)
    public List<Notification> getRecent(Integer userId) {
        return notificationRepository.findTop100ByUserIdOrderByCreatedAtDescIdDesc(userId);
    }

    @Transactional(readOnly = true)
    public long countUnreadByEmail(String email) {
        return notificationRepository.countByUserEmailIgnoreCaseAndReadFalse(email);
    }

    @Transactional
    public void markRead(Integer userId, Integer notificationId) {
        Notification notification = notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new BusinessException("Уведомление не найдено"));
        notification.setRead(true);
    }

    @Transactional
    public void markAllRead(Integer userId) {
        notificationRepository.markAllRead(userId);
    }

    private String money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
