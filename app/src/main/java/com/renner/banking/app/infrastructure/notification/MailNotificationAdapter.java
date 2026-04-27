package com.renner.banking.app.infrastructure.notification;

import com.renner.banking.app.config.AppNotificationProperties;
import com.renner.banking.core.application.dto.TransferNotificationContext;
import com.renner.banking.core.domain.entity.Account;
import com.renner.banking.core.domain.port.NotificationPort;
import com.renner.banking.core.domain.repository.AccountRepository;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.MessageSource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Envia e-mail via SMTP (Mailpit). Falhas de envio são apenas logadas para não reverter a transferência.
 */
@Component
@ConditionalOnProperty(prefix = "app.notification.mail", name = "enabled", havingValue = "true")
public class MailNotificationAdapter implements NotificationPort {

    private static final Logger log = LoggerFactory.getLogger(MailNotificationAdapter.class);

    private static final String TEMPLATE_PATH = "templates/email/transfer-success.html";

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    private final JavaMailSender mailSender;
    private final MessageSource messageSource;
    private final AccountRepository accountRepository;
    private final AppNotificationProperties properties;

    public MailNotificationAdapter(
        JavaMailSender mailSender,
        MessageSource messageSource,
        AccountRepository accountRepository,
        AppNotificationProperties properties
    ) {
        this.mailSender = mailSender;
        this.messageSource = messageSource;
        this.accountRepository = accountRepository;
        this.properties = properties;
    }

    @Override
    public void notifyTransferSuccess(TransferNotificationContext context) {
        try {
            Account from = accountRepository.findById(context.fromAccountId()).orElse(null);
            Account to = accountRepository.findById(context.toAccountId()).orElse(null);
            String fromName = from != null ? safe(from.getName()) : "?";
            String toName = to != null ? safe(to.getName()) : "?";
            String owner = from != null && from.getOwnerUsername() != null ? from.getOwnerUsername() : "?";
            String toOwner = to != null && to.getOwnerUsername() != null ? to.getOwnerUsername() : "—";
            String recipient = resolveRecipient(toOwner);
            if (recipient == null) {
                log.info("Notificacao por e-mail ignorada: sem e-mail mapeado para usuario destino={}", toOwner);
                return;
            }

            Locale locale = PT_BR;
            String subject = messageSource.getMessage("email.transfer.success.subject", null, locale);
            String transferBadge = messageSource.getMessage("email.transfer.badge", null, locale);
            String labelFrom = messageSource.getMessage("email.transfer.labelFrom", null, locale);
            String labelTo = messageSource.getMessage("email.transfer.labelTo", null, locale);
            String labelInbox = messageSource.getMessage("email.transfer.labelInbox", null, locale);

            String amountBrl = formatBrl(context.amount());
            String fromLine = buildPartyLine(fromName, context.fromAccountId(), owner);
            String toLine = buildPartyLine(toName, context.toAccountId(), toOwner);

            String html = renderTemplate(
                Map.of(
                    "EMAIL_SUBJECT", escapeHtml(subject),
                    "TRANSFER_BADGE", escapeHtml(transferBadge),
                    "LABEL_FROM", escapeHtml(labelFrom),
                    "LABEL_TO", escapeHtml(labelTo),
                    "LABEL_INBOX", escapeHtml(labelInbox),
                    "AMOUNT_BRL", escapeHtml(amountBrl),
                    "FROM_LINE", escapeHtml(fromLine),
                    "TO_LINE", escapeHtml(toLine),
                    "NOTIFICATION_INBOX_EMAIL", escapeHtml(recipient)
                )
            );

            var mime = mailSender.createMimeMessage();
            var helper = new MimeMessageHelper(mime, true, StandardCharsets.UTF_8.name());
            helper.setFrom(properties.getFromAddress());
            helper.setTo(recipient);
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(mime);
            log.debug("Notificacao de transferencia enviada para {}", recipient);
        } catch (Exception e) {
            log.warn("Falha ao enviar e-mail de notificacao (transferencia ja concluida): {}", e.getMessage());
        }
    }

    private String resolveRecipient(String ownerUsername) {
        if (ownerUsername == null) {
            return null;
        }
        return properties.getRecipientEmails()
            .entrySet()
            .stream()
            .filter(e -> Objects.equals(e.getKey(), ownerUsername))
            .map(Map.Entry::getValue)
            .filter(v -> v != null && !v.isBlank())
            .findFirst()
            .orElse(null);
    }

    private static String buildPartyLine(String accountName, Long accountId, String username) {
        return accountName + " — conta ID " + accountId + " — usuario " + username;
    }

    private static String formatBrl(BigDecimal amount) {
        if (amount == null) {
            return "—";
        }
        NumberFormat fmt = NumberFormat.getCurrencyInstance(PT_BR);
        return fmt.format(amount);
    }

    private static String renderTemplate(Map<String, String> vars) throws IOException {
        String template;
        try (InputStream in = new ClassPathResource(TEMPLATE_PATH).getInputStream()) {
            template = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        String out = template;
        for (var e : vars.entrySet()) {
            out = out.replace("{{" + e.getKey() + "}}", e.getValue());
        }
        return out;
    }

    private static String safe(String s) {
        return s != null ? s : "";
    }

    private static String escapeHtml(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
