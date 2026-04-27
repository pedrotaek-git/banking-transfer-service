package com.renner.banking.core.application.dto;

import java.math.BigDecimal;

public record TransferCommand(Long fromAccountId, Long toAccountId, BigDecimal amount) {
}
