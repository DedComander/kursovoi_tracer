package com.financetracker.controller.api;

import com.financetracker.dto.ReportPeriod;
import com.financetracker.dto.api.AccountResponse;
import com.financetracker.dto.api.BudgetResponse;
import com.financetracker.dto.api.ReportSummary;
import com.financetracker.dto.api.TransactionResponse;
import com.financetracker.service.ReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping(value = "/api/v1", produces = MediaType.APPLICATION_JSON_VALUE)
public class ReportApiController {

    private final ReportService reportService;

    public ReportApiController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/summary")
    public ReportSummary summary(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            Principal principal) {
        return reportService.summary(principal.getName(), ReportPeriod.resolve(from, to));
    }

    @GetMapping("/accounts")
    public List<AccountResponse> accounts(Principal principal) {
        return reportService.accounts(principal.getName());
    }

    @GetMapping("/transactions")
    public List<TransactionResponse> transactions(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "50") int limit,
            Principal principal) {
        return reportService.transactions(
                principal.getName(), ReportPeriod.resolve(from, to), limit);
    }

    @GetMapping("/budgets")
    public List<BudgetResponse> budgets(Principal principal) {
        return reportService.budgets(principal.getName());
    }
}