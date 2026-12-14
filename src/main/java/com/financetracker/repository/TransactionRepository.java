package com.financetracker.repository;

import com.financetracker.model.Transaction;
import com.financetracker.model.enums.TransactionType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TransactionRepository extends JpaRepository<Transaction, Integer> {

    @EntityGraph(attributePaths = {"account", "category"})
    List<Transaction> findTop10ByUserIdOrderByDateDescIdDesc(Integer userId);

    @EntityGraph(attributePaths = {"account", "category"})
    List<Transaction> findTop100ByUserIdOrderByDateDescIdDesc(Integer userId);

    List<Transaction> findByUserIdAndDateBetween(Integer userId, LocalDate from, LocalDate to);

    @EntityGraph(attributePaths = {"account"})
    Optional<Transaction> findByIdAndUserId(Integer id, Integer userId);

    @EntityGraph(attributePaths = {"account", "category"})
    List<Transaction> findByUserIdAndDateBetweenOrderByDateDescIdDesc(
            Integer userId, LocalDate from, LocalDate to);

    /** Сумма операций по категории за период в базовой валюте пользователя. */
    @Query("select coalesce(sum(t.amountBase), 0) from Transaction t " +
           "where t.user.id = :userId and t.category.id = :categoryId and t.type = :type " +
           "and t.date between :from and :to")
    BigDecimal sumByUserCategoryTypeAndPeriod(@Param("userId") Integer userId,
                                              @Param("categoryId") Integer categoryId,
                                              @Param("type") TransactionType type,
                                              @Param("from") LocalDate from,
                                              @Param("to") LocalDate to);

    /** Сумма расходов по каждой категории за период (для расчёта израсходованного по лимитам). */
    @Query("select t.category.id, coalesce(sum(t.amountBase), 0) from Transaction t " +
           "where t.user.id = :userId and t.type = :type and t.date between :from and :to " +
           "group by t.category.id")
    List<Object[]> sumExpensesByCategory(@Param("userId") Integer userId,
                                         @Param("type") TransactionType type,
                                         @Param("from") LocalDate from,
                                         @Param("to") LocalDate to);
}
