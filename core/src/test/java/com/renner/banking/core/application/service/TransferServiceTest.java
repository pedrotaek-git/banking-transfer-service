package com.renner.banking.core.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.renner.banking.core.application.dto.TransferCommand;
import com.renner.banking.core.application.dto.TransferNotificationContext;
import com.renner.banking.core.domain.entity.Account;
import com.renner.banking.core.domain.entity.Transfer;
import com.renner.banking.core.domain.entity.TransferEventType;
import com.renner.banking.core.domain.exception.BusinessException;
import com.renner.banking.core.domain.exception.ResourceNotFoundException;
import com.renner.banking.core.domain.port.NotificationPort;
import com.renner.banking.core.domain.repository.AccountRepository;
import com.renner.banking.core.domain.repository.TransferRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private TransferRepository transferRepository;

    @Mock
    private NotificationPort notificationPort;

    @Mock
    private TransferEventService transferEventService;

    @InjectMocks
    private TransferService transferService;

    private Account source;
    private Account destination;

    @BeforeEach
    void setUp() {
        source = new Account("Alice", new BigDecimal("100.00"));
        destination = new Account("Bob", new BigDecimal("50.00"));
    }

    @Test
    void shouldTransferWhenCommandIsValid() {
        when(accountRepository.findById(1L)).thenReturn(Optional.of(source));
        when(accountRepository.findById(2L)).thenReturn(Optional.of(destination));
        when(transferRepository.save(any(Transfer.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Transfer result = transferService.transfer(new TransferCommand(1L, 2L, new BigDecimal("10.00")));

        assertThat(result.getAmount()).isEqualByComparingTo("10.00");
        assertThat(source.getBalance()).isEqualByComparingTo("90.00");
        assertThat(destination.getBalance()).isEqualByComparingTo("60.00");
        verify(transferEventService).register(
            null,
            1L,
            2L,
            new BigDecimal("10.00"),
            TransferEventType.SUCCESS,
            "event.transfer.success"
        );
        verify(notificationPort).notifyTransferSuccess(
            new TransferNotificationContext(1L, 2L, new BigDecimal("10.00"), "message.transfer.notification.success")
        );
    }

    @Test
    void shouldFailWhenInsufficientBalance() {
        when(accountRepository.findById(1L)).thenReturn(Optional.of(source));
        when(accountRepository.findById(2L)).thenReturn(Optional.of(destination));

        assertThatThrownBy(() -> transferService.transfer(new TransferCommand(1L, 2L, new BigDecimal("200.00"))))
            .isInstanceOf(BusinessException.class)
            .hasMessage("error.transfer.insufficientBalance");

        verify(transferEventService).register(
            null,
            1L,
            2L,
            new BigDecimal("200.00"),
            TransferEventType.FAILURE,
            "error.transfer.insufficientBalance"
        );
        verify(transferRepository, never()).save(any());
        verify(notificationPort, never()).notifyTransferSuccess(any(TransferNotificationContext.class));
    }

    @Test
    void shouldFailWhenAccountNotFound() {
        when(accountRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transferService.transfer(new TransferCommand(1L, 2L, new BigDecimal("10.00"))))
            .isInstanceOf(ResourceNotFoundException.class)
            .hasMessage("error.account.notFound");
    }

    @Test
    void shouldFailWhenDestinationAccountNotFound() {
        when(accountRepository.findById(1L)).thenReturn(Optional.of(source));
        when(accountRepository.findById(2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transferService.transfer(new TransferCommand(1L, 2L, new BigDecimal("10.00"))))
            .isInstanceOf(ResourceNotFoundException.class)
            .hasMessage("error.account.notFound");
    }

    @Test
    void shouldFailWhenAmountIsNull() {
        assertThatThrownBy(() -> transferService.transfer(new TransferCommand(1L, 2L, null)))
            .isInstanceOf(BusinessException.class)
            .hasMessage("error.transfer.invalidAmount");

        verify(transferEventService).register(
            null,
            1L,
            2L,
            null,
            TransferEventType.FAILURE,
            "error.transfer.invalidAmount"
        );
    }

    @Test
    void shouldFailWhenAmountIsZero() {
        assertThatThrownBy(() -> transferService.transfer(new TransferCommand(1L, 2L, BigDecimal.ZERO)))
            .isInstanceOf(BusinessException.class)
            .hasMessage("error.transfer.invalidAmount");
    }

    @Test
    void shouldFailWhenSourceAccountIsNull() {
        assertThatThrownBy(() -> transferService.transfer(new TransferCommand(null, 2L, new BigDecimal("10.00"))))
            .isInstanceOf(BusinessException.class)
            .hasMessage("error.transfer.invalidAccount");
    }

    @Test
    void shouldFailWhenDestinationAccountIsNull() {
        assertThatThrownBy(() -> transferService.transfer(new TransferCommand(1L, null, new BigDecimal("10.00"))))
            .isInstanceOf(BusinessException.class)
            .hasMessage("error.transfer.invalidAccount");
    }

    @Test
    void shouldFailWhenSourceAndDestinationAreSame() {
        assertThatThrownBy(() -> transferService.transfer(new TransferCommand(1L, 1L, new BigDecimal("10.00"))))
            .isInstanceOf(BusinessException.class)
            .hasMessage("error.transfer.sameAccount");
    }

    @Test
    void shouldMapOptimisticLockToBusinessErrorAfterRetries() {
        assertThatThrownBy(() -> transferService.recover(
            new org.springframework.orm.ObjectOptimisticLockingFailureException("Account", 1L),
            new TransferCommand(1L, 2L, new BigDecimal("10.00"))
        ))
            .isInstanceOf(BusinessException.class)
            .hasMessage("error.transfer.concurrentModification");
    }
}
