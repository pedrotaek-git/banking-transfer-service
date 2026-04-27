package com.renner.banking.app.api.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record TransferResponse(
    Long id,
    Long fromAccountId,
    Long toAccountId,
    BigDecimal amount,
    OffsetDateTime createdAt,
    String message
) {
}
