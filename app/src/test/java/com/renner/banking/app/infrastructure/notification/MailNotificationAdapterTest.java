package com.renner.banking.app.infrastructure.notification;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.renner.banking.app.config.AppNotificationProperties;
import com.renner.banking.core.application.dto.TransferNotificationContext;
import com.renner.banking.core.domain.entity.Account;
import com.renner.banking.core.domain.repository.AccountRepository;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.MessageSource;
import org.springframework.mail.javamail.JavaMailSender;

@ExtendWith(MockitoExtension.class)
class MailNotificationAdapterTest {

    @Mock
    private JavaMailSender mailSender;

    @Mock
    private MessageSource messageSource;

    @Mock
    private AccountRepository accountRepository;

    private AppNotificationProperties properties;
    private MailNotificationAdapter adapter;

    @BeforeEach
    void setUp() {
        properties = new AppNotificationProperties();
        properties.setFromAddress("noreply@banking-transfer.local");
        properties.setRecipientEmails(
            Map.of(
                "customer1", "customer1@test.com",
                "customer2", "customer2@test.com",
                "customer3", "customer3@test.com"
            )
        );
        adapter = new MailNotificationAdapter(mailSender, messageSource, accountRepository, properties);
    }

    @Test
    void shouldSendEmailToDestinationCustomerWhenTransferSucceeds() throws Exception {
        TransferNotificationContext context = new TransferNotificationContext(1L, 2L, new BigDecimal("25.00"), "message.transfer.notification.success");
        Account from = new Account("Cliente A", "customer1", new BigDecimal("1000.00"));
        Account to = new Account("Cliente B", "customer2", new BigDecimal("500.00"));
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));

        when(accountRepository.findById(1L)).thenReturn(Optional.of(from));
        when(accountRepository.findById(2L)).thenReturn(Optional.of(to));
        when(messageSource.getMessage(eq("email.transfer.success.subject"), any(), any())).thenReturn("Transferencia concluida");
        when(messageSource.getMessage(eq("email.transfer.badge"), any(), any())).thenReturn("Transferencia concluida (simulacao)");
        when(messageSource.getMessage(eq("email.transfer.labelFrom"), any(), any())).thenReturn("Quem transferiu");
        when(messageSource.getMessage(eq("email.transfer.labelTo"), any(), any())).thenReturn("Quem recebe");
        when(messageSource.getMessage(eq("email.transfer.labelInbox"), any(), any())).thenReturn("E-mail de destino");
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        adapter.notifyTransferSuccess(context);

        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(captor.capture());
        MimeMessage sent = captor.getValue();
        org.junit.jupiter.api.Assertions.assertEquals("customer2@test.com", sent.getAllRecipients()[0].toString());
    }

    @Test
    void shouldNotSendEmailWhenDestinationCustomerHasNoEmailMapping() {
        properties.setRecipientEmails(Map.of("customer1", "customer1@test.com"));
        TransferNotificationContext context = new TransferNotificationContext(1L, 2L, new BigDecimal("10.00"), "message.transfer.notification.success");
        Account from = new Account("Cliente A", "customer1", new BigDecimal("1000.00"));
        Account to = new Account("Cliente B", "customer2", new BigDecimal("500.00"));

        when(accountRepository.findById(1L)).thenReturn(Optional.of(from));
        when(accountRepository.findById(2L)).thenReturn(Optional.of(to));

        adapter.notifyTransferSuccess(context);

        verify(mailSender, never()).send(any(MimeMessage.class));
    }
}
