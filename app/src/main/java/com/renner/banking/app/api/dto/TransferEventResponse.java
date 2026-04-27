package com.renner.banking.app.api.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record TransferEventResponse(
    Long id,
    Long transferId,
    Long fromAccountId,
    Long toAccountId,
    BigDecimal amount,
    String eventType,
    String eventCode,
    OffsetDateTime createdAt
) {
}
