package com.financetracker.controller;

import com.financetracker.dto.ReportPeriod;
import com.financetracker.exception.BusinessException;
import com.financetracker.service.PdfReportService;
import com.financetracker.service.ReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.time.LocalDate;

@Controller
public class ReportController {

    private final ReportService reportService;
    private final PdfReportService pdfReportService;

    public ReportController(ReportService reportService,
                            PdfReportService pdfReportService) {
        this.reportService = reportService;
        this.pdfReportService = pdfReportService;
    }

    @GetMapping("/reports")
    public String reports(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            Principal principal,
            Model model) {
        ReportPeriod period;
        try {
            period = ReportPeriod.resolve(from, to);
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            period = ReportPeriod.resolve(null, null);
        }

        String email = principal.getName();
        model.addAttribute("dateFrom", period.from());
        model.addAttribute("dateTo", period.to());
        model.addAttribute("summary", reportService.summary(email, period));
        model.addAttribute("accounts", reportService.accounts(email));
        model.addAttribute("budgets", reportService.budgets(email));
        return "reports";
    }

    @GetMapping("/reports/pdf")
    public ResponseEntity<byte[]> pdf(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            Principal principal) {
        ReportPeriod period;
        try {
            period = ReportPeriod.resolve(from, to);
        } catch (BusinessException e) {
            return ResponseEntity.badRequest()
                    .contentType(MediaType.TEXT_PLAIN)
                    .body(e.getMessage().getBytes(StandardCharsets.UTF_8));
        }

        byte[] body = pdfReportService.build(principal.getName(), period);
        String filename = "report-" + period.from() + "_" + period.to() + ".pdf";
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + filename + "\"")
                .body(body);
    }
}
