package com.financetracker.repository;

import com.financetracker.model.Budget;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BudgetRepository extends JpaRepository<Budget, Integer> {

    /** Активные лимиты пользователя вместе с категорией (fetch join). */
    @EntityGraph(attributePaths = {"category"})
    List<Budget> findByUserIdAndActiveTrueOrderByIdAsc(Integer userId);

    /** Активный лимит пользователя по конкретной категории. */
    @EntityGraph(attributePaths = {"category"})
    Optional<Budget> findByUserIdAndCategoryIdAndActiveTrue(Integer userId, Integer categoryId);

    /** Проверка: есть ли уже активный лимит на эту категорию. */
    boolean existsByUserIdAndCategoryIdAndActiveTrue(Integer userId, Integer categoryId);

    /** Лимит конкретного пользователя (для отключения). */
    @EntityGraph(attributePaths = {"category"})
    Optional<Budget> findByIdAndUserId(Integer id, Integer userId);
}
