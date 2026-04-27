package com.renner.banking.app.infrastructure.notification;

import com.renner.banking.core.application.dto.TransferNotificationContext;
import com.renner.banking.core.domain.port.NotificationPort;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Locale;

/**
 * Notificação mock (log). Ativo quando envio SMTP está desligado (testes ou perfil sem Mailpit).
 */
@Component
@ConditionalOnProperty(prefix = "app.notification.mail", name = "enabled", havingValue = "false", matchIfMissing = true)
public class MockNotificationAdapter implements NotificationPort {

    private static final Logger log = LoggerFactory.getLogger(MockNotificationAdapter.class);

    private final MessageSource messageSource;

    public MockNotificationAdapter(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    @Override
    public void notifyTransferSuccess(TransferNotificationContext context) {
        String localizedMessage = messageSource.getMessage(context.messageKey(), null, Locale.getDefault());
        log.info(
            "Mock notification — fromAccountId={} toAccountId={} amount={} message={}",
            context.fromAccountId(),
            context.toAccountId(),
            context.amount(),
            localizedMessage
        );
    }
}
