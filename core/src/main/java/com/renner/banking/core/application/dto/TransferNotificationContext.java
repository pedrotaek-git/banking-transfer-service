package com.renner.banking.core.application.dto;

import java.math.BigDecimal;

/**
 * Dados mínimos para notificar o cliente após transferência bem-sucedida (canal mock, log ou e-mail).
 */
public record TransferNotificationContext(
    Long fromAccountId,
    Long toAccountId,
    BigDecimal amount,
    String messageKey
) {}
