package com.renner.banking.app.api.dto;

import java.math.BigDecimal;

public record AccountResponse(
    Long id,
    String name,
    BigDecimal balance
) {
}
