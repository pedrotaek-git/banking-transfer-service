package com.renner.banking.app.api.controller;

import com.renner.banking.app.api.dto.AccountResponse;
import com.renner.banking.core.domain.repository.AccountRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/accounts")
@Tag(name = "Accounts", description = "Endpoints de contas")
public class AccountController {

    private final AccountRepository accountRepository;

    public AccountController(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Lista todas as contas (somente ADMIN)")
    public List<AccountResponse> listAccounts() {
        return accountRepository.findAll()
            .stream()
            .map(account -> new AccountResponse(account.getId(), account.getName(), account.getBalance()))
            .toList();
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "Lista as contas do cliente autenticado")
    public List<AccountResponse> listMyAccounts(Authentication authentication) {
        return accountRepository.findByOwnerUsername(authentication.getName())
            .stream()
            .map(account -> new AccountResponse(account.getId(), account.getName(), account.getBalance()))
            .toList();
    }
}
