package com.financetracker.service;

import com.financetracker.event.BudgetExceededEvent;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final SpringTemplateEngine templateEngine;
    private final boolean enabled;
    private final String from;
    private final String appUrl;

    public EmailService(ObjectProvider<JavaMailSender> mailSenderProvider,
                        SpringTemplateEngine templateEngine,
                        @Value("${app.mail.enabled:false}") boolean enabled,
                        @Value("${app.mail.from:no-reply@finance-tracker.local}") String from,
                        @Value("${app.mail.app-url:http://localhost:8099}") String appUrl) {
        this.mailSenderProvider = mailSenderProvider;
        this.templateEngine = templateEngine;
        this.enabled = enabled;
        this.from = from;
        this.appUrl = appUrl;
    }

    /**
     * Вызывается после успешного коммита транзакции.
     * fallbackExecution=true позволяет отправлять письмо и без транзакции,
     * например при прямом вызове из теста.
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onBudgetExceeded(BudgetExceededEvent event) {
        sendBudgetExceeded(event);
    }

    public void sendBudgetExceeded(BudgetExceededEvent event) {
        String subject = "Превышен лимит: " + event.categoryName();
        String plainText = plainText(event);

        if (!enabled) {
            log.info("""
                    
                    --- ПИСЬМО (app.mail.enabled=false, отправка отключена) ---
                    Кому: {}
                    Тема: {}
                    {}
                    ---------------------------------------------------------""",
                    event.email(), subject, plainText);
            return;
        }

        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null) {
            log.warn("app.mail.enabled=true, но SMTP не настроен. "
                            + "Задайте spring.mail.host в application-local.properties. "
                            + "Письмо для {} выведено в лог:\n{}",
                    event.email(), plainText);
            return;
        }

        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(event.email());
            helper.setSubject(subject);
            helper.setText(plainText, html(event));
            sender.send(message);
            log.info("Письмо о превышении лимита отправлено на {}", event.email());
        } catch (MessagingException | MailException e) {
            log.error("Не удалось отправить письмо на {}: {}", event.email(), e.getMessage());
        }
    }

    private String html(BudgetExceededEvent event) {
        Context context = new Context(Locale.forLanguageTag("ru"));
        context.setVariable("userName", event.userName());
        context.setVariable("categoryName", event.categoryName());
        context.setVariable("spent", event.spent());
        context.setVariable("limit.html", event.limit());
        context.setVariable("overrun", event.overrun());
        context.setVariable("currency", event.currency());
        context.setVariable("periodLabel", event.periodLabel());
        context.setVariable("appUrl", appUrl);
        return templateEngine.process("mail/limit.html", context);
    }

    private String plainText(BudgetExceededEvent event) {
        return """
                Здравствуйте, %s!
                
                Расходы по категории «%s» за %s превысили лимит.
                Израсходовано: %s %s
                Лимит: %s %s
                Перерасход: %s %s
                
                Открыть бюджеты: %s/budgets
                
                Finance Tracker
                """.formatted(
                event.userName(),
                event.categoryName(),
                event.periodLabel(),
                money(event.spent()), event.currency(),
                money(event.limit()), event.currency(),
                money(event.overrun()), event.currency(),
                appUrl);
    }

    private String money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}