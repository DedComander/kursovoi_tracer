package com.financetracker.service;

import com.financetracker.exception.BusinessException;
import com.financetracker.model.ExchangeRate;
import com.financetracker.model.enums.Currency;
import com.financetracker.repository.ExchangeRateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

@Service
public class CurrencyService {

    private final ExchangeRateRepository rateRepository;

    public CurrencyService(ExchangeRateRepository rateRepository) {
        this.rateRepository = rateRepository;
    }

    /** Курс from → to на дату (если на дату курса нет — берётся последний известный). */
    @Transactional(readOnly = true)
    public BigDecimal rate(Currency from, Currency to, LocalDate date) {
        if (from == to) {
            return BigDecimal.ONE;
        }
        return rateRepository
                .findFirstByFromCurrencyAndToCurrencyAndDateLessThanEqualOrderByDateDesc(from, to, date)
                .or(() -> rateRepository.findFirstByFromCurrencyAndToCurrencyOrderByDateDesc(from, to))
                .map(ExchangeRate::getRate)
                .orElseThrow(() -> new BusinessException("Нет курса " + from + " → " + to));
    }

    public BigDecimal convert(BigDecimal amount, Currency from, Currency to, LocalDate date) {
        return amount.multiply(rate(from, to, date)).setScale(2, RoundingMode.HALF_UP);
    }
}
