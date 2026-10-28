package com.financetracker.repository;

import com.financetracker.model.Transaction;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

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
}
