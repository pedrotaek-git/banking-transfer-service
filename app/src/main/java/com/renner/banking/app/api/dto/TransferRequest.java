package com.renner.banking.app.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record TransferRequest(
    @NotNull(message = "error.validation.fromAccount.required") Long fromAccountId,
    @NotNull(message = "error.validation.toAccount.required") Long toAccountId,
    @NotNull(message = "error.validation.amount.required")
    @DecimalMin(value = "0.01", message = "error.validation.amount.min")
    BigDecimal amount
) {
}
