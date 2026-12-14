package com.financetracker.service;

import com.financetracker.dto.ReportPeriod;
import com.financetracker.dto.api.AccountResponse;
import com.financetracker.dto.api.BudgetResponse;
import com.financetracker.dto.api.CategoryExpense;
import com.financetracker.dto.api.ReportSummary;
import com.financetracker.dto.api.TransactionResponse;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** Формирование PDF-отчёта по данным REST-сервиса. */
@Service
public class PdfReportService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final Locale RU = Locale.forLanguageTag("ru-RU");
    private static final Color HEAD = new Color(224, 234, 246);
    private static final Color LINE = new Color(185, 198, 214);

    private final ReportService reportService;

    public PdfReportService(ReportService reportService) {
        this.reportService = reportService;
    }

    public byte[] build(String email, ReportPeriod period) {
        ReportSummary summary = reportService.summary(email, period);
        List<AccountResponse> accounts = reportService.accounts(email);
        List<BudgetResponse> budgets = reportService.budgets(email);
        List<TransactionResponse> transactions = reportService.transactions(email, period, 50);

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 42, 42);
            PdfWriter.getInstance(document, out);
            document.addTitle("Финансовый отчёт");
            document.addCreator("Finance Tracker");
            document.open();

            Styles styles = styles();
            try {
                writeHeader(document, period, summary, styles);
                writeSummary(document, summary, styles);
                writeCategories(document, summary, styles);
                writeAccounts(document, accounts, summary.currency(), styles);
                writeBudgets(document, budgets, styles);
                writeTransactions(document, transactions, styles);
            } finally {
                document.close();
            }
            return out.toByteArray();
        } catch (DocumentException | IOException e) {
            throw new IllegalStateException("Не удалось сформировать PDF-отчёт", e);
        }
    }

    private void writeHeader(Document doc, ReportPeriod period,
                             ReportSummary summary, Styles s) throws DocumentException {
        doc.add(new Paragraph("Финансовый отчёт", s.title()));
        Paragraph sub = new Paragraph(
                "Период: " + DATE.format(period.from()) + " — " + DATE.format(period.to())
                        + " · базовая валюта: " + summary.currency()
                        + " · операций: " + summary.transactionCount(), s.small());
        sub.setSpacingAfter(14);
        doc.add(sub);
    }

    private void writeSummary(Document doc, ReportSummary summary,
                              Styles s) throws DocumentException {
        doc.add(new Paragraph("Сводка", s.section()));
        PdfPTable table = table(35, 65);
        row(table, "Доходы за период", money(summary.income(), summary.currency()), s);
        row(table, "Расходы за период", money(summary.expense(), summary.currency()), s);
        row(table, "Текущий баланс счетов", money(summary.balance(), summary.currency()), s);
        row(table, "Количество операций", String.valueOf(summary.transactionCount()), s);
        doc.add(table);
    }

    private void writeCategories(Document doc, ReportSummary summary,
                                 Styles s) throws DocumentException {
        doc.add(new Paragraph("Расходы по категориям", s.section()));
        if (summary.expensesByCategory().isEmpty()) {
            doc.add(new Paragraph("За выбранный период расходов нет.", s.regular()));
            return;
        }
        PdfPTable table = table(65, 35);
        header(table, s, "Категория", "Сумма");
        for (CategoryExpense item : summary.expensesByCategory()) {
            table.addCell(cell(item.category(), s.regular(), Element.ALIGN_LEFT));
            table.addCell(cell(money(item.amount(), summary.currency()),
                    s.regular(), Element.ALIGN_RIGHT));
        }
        doc.add(table);
    }

    private void writeAccounts(Document doc, List<AccountResponse> accounts,
                               String baseCurrency, Styles s) throws DocumentException {
        doc.add(new Paragraph("Счета", s.section()));
        if (accounts.isEmpty()) {
            doc.add(new Paragraph("Активных счетов нет.", s.regular()));
            return;
        }
        PdfPTable table = table(28, 20, 10, 21, 21);
        header(table, s, "Счёт", "Тип", "Валюта", "Баланс", "В базовой");
        for (AccountResponse a : accounts) {
            table.addCell(cell(a.name(), s.regular(), Element.ALIGN_LEFT));
            table.addCell(cell(accountType(a.type()), s.regular(), Element.ALIGN_LEFT));
            table.addCell(cell(a.currency(), s.regular(), Element.ALIGN_CENTER));
            table.addCell(cell(money(a.balance(), a.currency()),
                    s.regular(), Element.ALIGN_RIGHT));
            table.addCell(cell(money(a.balanceInBase(), baseCurrency),
                    s.regular(), Element.ALIGN_RIGHT));
        }
        doc.add(table);
    }

    private void writeBudgets(Document doc, List<BudgetResponse> budgets,
                              Styles s) throws DocumentException {
        doc.add(new Paragraph("Лимиты", s.section()));
        if (budgets.isEmpty()) {
            doc.add(new Paragraph("Активных лимитов нет.", s.regular()));
            return;
        }
        PdfPTable table = table(30, 20, 20, 10, 20);
        header(table, s, "Категория", "Лимит", "Израсходовано", "Валюта", "Превышение");
        for (BudgetResponse b : budgets) {
            Font spentFont = b.exceeded() ? s.red() : s.regular();
            table.addCell(cell(b.category(), s.regular(), Element.ALIGN_LEFT));
            table.addCell(cell(money(b.limitAmount(), b.currency()),
                    s.regular(), Element.ALIGN_RIGHT));
            table.addCell(cell(money(b.spent(), b.currency()), spentFont, Element.ALIGN_RIGHT));
            table.addCell(cell(b.currency(), s.regular(), Element.ALIGN_CENTER));
            table.addCell(cell(b.exceeded() ? "да" : "нет", spentFont, Element.ALIGN_CENTER));
        }
        doc.add(table);
    }

    private void writeTransactions(Document doc, List<TransactionResponse> transactions,
                                   Styles s) throws DocumentException {
        doc.add(new Paragraph("Последние операции (до 50)", s.section()));
        if (transactions.isEmpty()) {
            doc.add(new Paragraph("Операций за выбранный период нет.", s.regular()));
            return;
        }
        PdfPTable table = table(12, 10, 20, 20, 19, 19);
        header(table, s, "Дата", "Тип", "Категория", "Счёт", "Сумма", "Описание");
        for (TransactionResponse t : transactions) {
            String description = t.description() == null || t.description().isBlank()
                    ? "—" : t.description();
            table.addCell(cell(DATE.format(t.date()), s.regular(), Element.ALIGN_LEFT));
            table.addCell(cell(transactionType(t.type()), s.regular(), Element.ALIGN_LEFT));
            table.addCell(cell(t.category() == null ? "—" : t.category(),
                    s.regular(), Element.ALIGN_LEFT));
            table.addCell(cell(t.account(), s.regular(), Element.ALIGN_LEFT));
            table.addCell(cell(money(t.amount(), t.currency()),
                    s.regular(), Element.ALIGN_RIGHT));
            table.addCell(cell(description, s.regular(), Element.ALIGN_LEFT));
        }
        doc.add(table);
    }

    private PdfPTable table(float... widths) {
        PdfPTable table = new PdfPTable(widths);
        table.setWidthPercentage(100);
        table.setSpacingBefore(4);
        table.setSpacingAfter(12);
        return table;
    }

    private void header(PdfPTable table, Styles s, String... titles) {
        for (String title : titles) {
            PdfPCell cell = cell(title, s.bold(), Element.ALIGN_LEFT);
            cell.setBackgroundColor(HEAD);
            table.addCell(cell);
        }
        table.setHeaderRows(1);
    }

    private void row(PdfPTable table, String label, String value, Styles s) {
        table.addCell(cell(label, s.bold(), Element.ALIGN_LEFT));
        table.addCell(cell(value, s.regular(), Element.ALIGN_RIGHT));
    }

    private PdfPCell cell(String text, Font font, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text == null ? "" : text, font));
        cell.setPadding(5);
        cell.setBorderColor(LINE);
        cell.setHorizontalAlignment(alignment);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        return cell;
    }

    private String money(BigDecimal value, String currency) {
        DecimalFormat format = new DecimalFormat(
                "#,##0.00", DecimalFormatSymbols.getInstance(RU));
        return format.format(value) + " " + currency;
    }

    private String accountType(String type) {
        return switch (type) {
            case "CASH" -> "Наличные";
            case "CARD" -> "Банковская карта";
            case "E_WALLET" -> "Электронный кошелёк";
            case "SAVINGS" -> "Сберегательный";
            default -> type;
        };
    }

    private String transactionType(String type) {
        return switch (type) {
            case "INCOME" -> "Доход";
            case "EXPENSE" -> "Расход";
            case "TRANSFER" -> "Перевод";
            default -> type;
        };
    }

    private Styles styles() throws IOException, DocumentException {
        BaseFont regular = baseFont("fonts/arial.ttf");
        BaseFont bold = baseFont("fonts/arialbd.ttf");
        return new Styles(
                new Font(regular, 10, Font.NORMAL, new Color(45, 45, 45)),
                new Font(bold, 10, Font.BOLD, Color.BLACK),
                new Font(bold, 18, Font.BOLD, new Color(28, 52, 84)),
                new Font(bold, 12, Font.BOLD, new Color(28, 52, 84)),
                new Font(regular, 9, Font.NORMAL, new Color(110, 110, 110)),
                new Font(bold, 10, Font.BOLD, new Color(180, 30, 45)));
    }

    private BaseFont baseFont(String path) throws IOException, DocumentException {
        ClassPathResource resource = new ClassPathResource(path);
        if (!resource.exists()) {
            throw new IllegalStateException("Не найден шрифт " + path
                    + ". Скопируйте arial.ttf и arialbd.ttf в src/main/resources/fonts/");
        }
        try (InputStream in = resource.getInputStream()) {
            return BaseFont.createFont(path, BaseFont.IDENTITY_H,
                    BaseFont.EMBEDDED, true, in.readAllBytes(), null);
        }
    }

    private record Styles(Font regular, Font bold, Font title,
                          Font section, Font small, Font red) {
    }
}
