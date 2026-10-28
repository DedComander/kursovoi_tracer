package com.financetracker.repository;

import com.financetracker.model.Account;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Integer> {
    List<Account> findByUserIdAndActiveTrueOrderByIdAsc(Integer userId);

    Optional<Account> findByIdAndUserId(Integer id, Integer userId);

    boolean existsByUserIdAndNameIgnoreCaseAndActiveTrue(Integer userId, String name);
}
