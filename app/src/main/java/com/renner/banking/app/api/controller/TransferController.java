package com.renner.banking.app.api.controller;

import com.renner.banking.app.api.dto.TransferRequest;
import com.renner.banking.app.api.dto.TransferResponse;
import com.renner.banking.app.api.dto.TransferEventResponse;
import com.renner.banking.core.application.dto.TransferCommand;
import com.renner.banking.core.application.service.TransferService;
import com.renner.banking.core.domain.exception.BusinessException;
import com.renner.banking.core.domain.exception.ResourceNotFoundException;
import com.renner.banking.core.domain.entity.Transfer;
import com.renner.banking.core.domain.repository.AccountRepository;
import com.renner.banking.core.domain.repository.TransferEventRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.context.MessageSource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api/transfers")
@Tag(name = "Transfers", description = "Endpoints de transferencias")
public class TransferController {

    private final TransferService transferService;
    private final MessageSource messageSource;
    private final TransferEventRepository transferEventRepository;
    private final AccountRepository accountRepository;

    public TransferController(
        TransferService transferService,
        MessageSource messageSource,
        TransferEventRepository transferEventRepository,
        AccountRepository accountRepository
    ) {
        this.transferService = transferService;
        this.messageSource = messageSource;
        this.transferEventRepository = transferEventRepository;
        this.accountRepository = accountRepository;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER')")
    @Operation(summary = "Executa transferencia entre contas")
    public TransferResponse transfer(
        @Valid @RequestBody TransferRequest request,
        Locale locale,
        Authentication authentication
    ) {
        if (isCustomer(authentication)) {
            String username = authentication.getName();
            var account = accountRepository.findById(request.fromAccountId())
                .orElseThrow(() -> new BusinessException("error.account.notFound"));
            if (!username.equals(account.getOwnerUsername())) {
                throw new BusinessException("error.transfer.forbiddenAccount");
            }
        }

        Transfer transfer = transferService.transfer(
            new TransferCommand(request.fromAccountId(), request.toAccountId(), request.amount())
        );
        String message = messageSource.getMessage("message.transfer.success", null, locale);
        return new TransferResponse(
            transfer.getId(),
            transfer.getFromAccountId(),
            transfer.getToAccountId(),
            transfer.getAmount(),
            transfer.getCreatedAt(),
            message
        );
    }

    @GetMapping("/events")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER')")
    @Operation(summary = "Consulta movimentacoes financeiras por eventos")
    public List<TransferEventResponse> listEvents(
        @RequestParam(name = "accountId", required = false) Long accountId,
        Authentication authentication
    ) {
        if (accountId != null) {
            var account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("error.account.notFound"));

            if (isCustomer(authentication) && !authentication.getName().equals(account.getOwnerUsername())) {
                throw new AccessDeniedException("error.auth.forbidden");
            }
        }

        List<com.renner.banking.core.domain.entity.TransferEvent> events;
        if (accountId == null) {
            events = transferEventRepository.findAllByOrderByCreatedAtDesc();
        } else {
            events = transferEventRepository.findByFromAccountIdOrToAccountIdOrderByCreatedAtDesc(accountId, accountId);
        }

        if (isCustomer(authentication)) {
            String username = authentication.getName();
            events = events.stream()
                .filter(event -> belongsToCustomer(username, event.getFromAccountId(), event.getToAccountId()))
                .toList();
        }

        return events.stream()
            .map(event -> new TransferEventResponse(
                event.getId(),
                event.getTransferId(),
                event.getFromAccountId(),
                event.getToAccountId(),
                event.getAmount(),
                event.getEventType().name(),
                event.getEventCode(),
                event.getCreatedAt()
            ))
            .toList();
    }

    private boolean isCustomer(Authentication authentication) {
        return authentication != null
            && authentication.getAuthorities().stream()
            .map(GrantedAuthority::getAuthority)
            .anyMatch("ROLE_CUSTOMER"::equals);
    }

    private boolean belongsToCustomer(String username, Long fromAccountId, Long toAccountId) {
        boolean isFromOwner = accountRepository.findById(fromAccountId)
            .map(account -> username.equals(account.getOwnerUsername()))
            .orElse(false);
        boolean isToOwner = accountRepository.findById(toAccountId)
            .map(account -> username.equals(account.getOwnerUsername()))
            .orElse(false);
        return isFromOwner || isToOwner;
    }
}
