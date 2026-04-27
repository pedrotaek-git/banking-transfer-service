package com.renner.banking.core.application.service;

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
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransferService {

    private final AccountRepository accountRepository;
    private final TransferRepository transferRepository;
    private final NotificationPort notificationPort;
    private final TransferEventService transferEventService;

    public TransferService(
        AccountRepository accountRepository,
        TransferRepository transferRepository,
        NotificationPort notificationPort,
        TransferEventService transferEventService
    ) {
        this.accountRepository = accountRepository;
        this.transferRepository = transferRepository;
        this.notificationPort = notificationPort;
        this.transferEventService = transferEventService;
    }

    @Transactional
    @Retryable(
        retryFor = ObjectOptimisticLockingFailureException.class,
        maxAttempts = 3,
        backoff = @Backoff(delay = 100, multiplier = 2)
    )
    public Transfer transfer(TransferCommand command) {
        try {
            validateCommand(command);

            Account sourceAccount = accountRepository.findById(command.fromAccountId())
                .orElseThrow(() -> new ResourceNotFoundException("error.account.notFound"));
            Account destinationAccount = accountRepository.findById(command.toAccountId())
                .orElseThrow(() -> new ResourceNotFoundException("error.account.notFound"));

            if (!sourceAccount.hasEnoughBalance(command.amount())) {
                throw new BusinessException("error.transfer.insufficientBalance");
            }

            sourceAccount.debit(command.amount());
            destinationAccount.credit(command.amount());

            accountRepository.save(sourceAccount);
            accountRepository.save(destinationAccount);

            Transfer transfer = transferRepository.save(
                new Transfer(command.fromAccountId(), command.toAccountId(), command.amount())
            );

            transferEventService.register(
                transfer.getId(),
                command.fromAccountId(),
                command.toAccountId(),
                command.amount(),
                TransferEventType.SUCCESS,
                "event.transfer.success"
            );

            notificationPort.notifyTransferSuccess(
                new TransferNotificationContext(
                    command.fromAccountId(),
                    command.toAccountId(),
                    command.amount(),
                    "message.transfer.notification.success"
                )
            );

            return transfer;
        } catch (BusinessException | ResourceNotFoundException ex) {
            transferEventService.register(
                null,
                command.fromAccountId(),
                command.toAccountId(),
                command.amount(),
                TransferEventType.FAILURE,
                ex.getMessage()
            );
            throw ex;
        }
    }

    @Recover
    public Transfer recover(ObjectOptimisticLockingFailureException ex, TransferCommand command) {
        transferEventService.register(
            null,
            command.fromAccountId(),
            command.toAccountId(),
            command.amount(),
            TransferEventType.FAILURE,
            "error.transfer.concurrentModification"
        );
        throw new BusinessException("error.transfer.concurrentModification");
    }

    private void validateCommand(TransferCommand command) {
        if (command.amount() == null || command.amount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("error.transfer.invalidAmount");
        }
        if (command.fromAccountId() == null || command.toAccountId() == null) {
            throw new BusinessException("error.transfer.invalidAccount");
        }
        if (command.fromAccountId().equals(command.toAccountId())) {
            throw new BusinessException("error.transfer.sameAccount");
        }
    }
}
