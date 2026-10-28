package com.financetracker.repository;

import com.financetracker.model.ExchangeRate;
import com.financetracker.model.enums.Currency;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;

public interface ExchangeRateRepository extends JpaRepository<ExchangeRate, Integer> {

    Optional<ExchangeRate> findFirstByFromCurrencyAndToCurrencyAndDateLessThanEqualOrderByDateDesc(
            Currency from, Currency to, LocalDate date);

    Optional<ExchangeRate> findFirstByFromCurrencyAndToCurrencyOrderByDateDesc(Currency from, Currency to);
}
